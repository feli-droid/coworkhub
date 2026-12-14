const sesion = Sesion.exigir();

const CATALOGOS = [
    { titulo: 'Sedes', url: '/api/sedes', dto: 'LocationRequest' },
    { titulo: 'Salas', url: '/api/salas', dto: 'RoomRequest' },
    { titulo: 'Equipamiento', url: '/api/equipamientos', dto: 'EquipmentRequest' },
    { titulo: 'Servicios adicionales', url: '/api/servicios-adicionales', dto: 'AdditionalServiceRequest' },
    { titulo: 'Planes', url: '/api/planes', dto: 'MembershipPlanRequest' }
];

let actual = CATALOGOS[0];
let filas = [];
let editando = null;

if (sesion) iniciar();

function iniciar() {
    barra('catalogos.html');
    $('#pestanas').innerHTML = CATALOGOS.map((c, i) => `<button type="button" data-i="${i}">${c.titulo}</button>`).join('');
    $('#pestanas').addEventListener('click', e => {
        const b = e.target.closest('[data-i]');
        if (b) elegir(CATALOGOS[b.dataset.i]);
    });

    if (Sesion.esAdmin()) {
        $('#nuevo').hidden = false;
        $('#nuevo').onclick = () => abrirFormulario(null);
        $('#tabla').addEventListener('click', accionTabla);
        $('#form-catalogo').addEventListener('submit', guardar);
        $('#cerrar-form').onclick = () => { $('#panel-form').hidden = true; };
    }
    elegir(actual);
}

function elegir(catalogo) {
    actual = catalogo;
    $('#panel-form').hidden = true;
    aviso($('#mensaje'), '');
    document.querySelectorAll('#pestanas button').forEach(b =>
        b.classList.toggle('activa', CATALOGOS[b.dataset.i] === catalogo));
    cargar();
}

/** Columnas tomadas del JSON; se ocupa xxxId si existe xxxNombre. */
function columnas() {
    const claves = [...new Set(filas.flatMap(f => Object.keys(f)))];
    const cols = claves
        .filter(k => !(k.endsWith('Id') && claves.includes(k.replace(/Id$/, 'Nombre'))))
        .map(k => ({ titulo: k === 'id' ? '#' : etiqueta(k), html: f => celda(k, f[k]) }));

    if (Sesion.esAdmin()) {
        cols.push({ titulo: 'Acciones', html: f => `<div class="acciones">
            <button type="button" class="btn-sec btn-mini" data-editar="${f.id}">Editar</button>
            <button type="button" class="btn-peligro btn-mini" data-eliminar="${f.id}">Eliminar</button>
        </div>` });
    }
    return cols;
}

async function cargar() {
    try {
        filas = lista(await api('GET', actual.url));
        $('#tabla').innerHTML = tabla(filas, columnas());
    } catch (err) {
        aviso($('#mensaje'), textoError(err));
    }
}

async function accionTabla(e) {
    const editar = e.target.closest('[data-editar]');
    const eliminar = e.target.closest('[data-eliminar]');

    if (editar) return abrirFormulario(filas.find(f => f.id == editar.dataset.editar));

    if (eliminar) {
        const id = eliminar.dataset.eliminar;
        if (!confirm(`¿Eliminar el registro #${id} de ${actual.titulo}?`)) return;
        try {
            await api('DELETE', `${actual.url}/${id}`);
            aviso($('#mensaje'), `Registro #${id} eliminado`, 'ok');
            cargar();
        } catch (err) {
            aviso($('#mensaje'), textoError(err));
        }
    }
}

async function abrirFormulario(fila) {
    editando = fila;
    const form = $('#form-catalogo');
    $('#form-titulo').textContent = fila ? `Editar ${actual.titulo.toLowerCase()} #${fila.id}` : `Nuevo · ${actual.titulo}`;
    $('#panel-form').hidden = false;

    // La respuesta trae "equipamiento" como lista; el formulario usa "equipamientoIds"
    const valores = fila ? { ...fila, equipamientoIds: (fila.equipamiento ?? []).map(e => e.id ?? e) } : {};
    try {
        const campos = await camposCuerpo('POST', actual.url, actual.dto);
        await construirFormulario(form, campos, { boton: fila ? 'Guardar cambios' : 'Crear', valores });
    } catch (err) {
        aviso(form, textoError(err));
    }
    $('#panel-form').scrollIntoView({ behavior: 'smooth' });
}

async function guardar(e) {
    e.preventDefault();
    const form = e.target;
    const resultado = form.querySelector('.resultado');
    try {
        if (editando) await api('PUT', `${actual.url}/${editando.id}`, leerFormulario(form));
        else await api('POST', actual.url, leerFormulario(form));
        $('#panel-form').hidden = true;
        aviso($('#mensaje'), editando ? `Registro #${editando.id} actualizado` : 'Registro creado', 'ok');
        cargar();
    } catch (err) {
        aviso(resultado, textoError(err));
    }
}