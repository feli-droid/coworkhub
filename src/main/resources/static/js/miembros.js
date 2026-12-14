const sesion = Sesion.exigir('ADMIN', 'RECEPTIONIST');
let consumoDe = null;

if (sesion) iniciar();

async function iniciar() {
    barra('miembros.html');
    $('#form-buscar').addEventListener('submit', e => { e.preventDefault(); cargar(); });
    $('#nuevo').onclick = abrirNuevo;
    $('#tabla').addEventListener('click', accionTabla);
    $('#form-mes').mes.addEventListener('change', verConsumo);
    $('#form-nuevo').addEventListener('submit', crear);
    cargar();
}

async function cargar() {
    const f = $('#form-buscar');
    try {
        const miembros = lista(await api('GET', '/api/miembros' + consulta({ nombre: f.nombre.value.trim(), estado: f.estado.value })));
        $('#tabla').innerHTML = tabla(miembros, [
            { titulo: '#', html: m => esc(m.id) },
            { titulo: 'Documento', html: m => esc(m.documento) },
            { titulo: 'Nombre', html: m => `<strong>${esc(m.nombreCompleto)}</strong>` },
            { titulo: 'Email', html: m => esc(m.email) },
            { titulo: 'Plan', html: m => esc(nombreDe(val(m, 'planNombre', 'plan'))) },
            { titulo: 'Usuario', html: m => esc(m.usuario ?? '—') },
            { titulo: 'Estado', html: m => estado(m.estado) },
            { titulo: 'Acciones', html: m => `<div class="acciones">
                <button type="button" class="btn-sec btn-mini" data-accion="consumo" data-id="${m.id}" data-nombre="${esc(m.nombreCompleto)}">Consumo</button>
                ${m.estado === 'SUSPENDED'
                    ? `<button type="button" class="btn-mini" data-accion="activ" data-id="${m.id}">Activar</button>`
                    : `<button type="button" class="btn-peligro btn-mini" data-accion="suspend" data-id="${m.id}">Suspender</button>`}
            </div>` }
        ]);
    } catch (err) {
        aviso($('#mensaje'), textoError(err));
    }
}

async function accionTabla(e) {
    const b = e.target.closest('button[data-accion]');
    if (!b) return;
    const { id, accion } = b.dataset;

    if (accion === 'consumo') {
        consumoDe = id;
        $('#consumo-titulo').textContent = `Consumo de ${b.dataset.nombre}`;
        $('#panel-consumo').hidden = false;
        await verConsumo();
        $('#panel-consumo').scrollIntoView({ behavior: 'smooth' });
        return;
    }
    if (accion === 'suspend' && !confirm(`¿Suspender al miembro #${id}? No podrá crear reservas.`)) return;

    b.disabled = true;
    try {
        await ejecutarAccion('/api/miembros', accion, [id]);
        aviso($('#mensaje'), `Miembro #${id} ${accion === 'suspend' ? 'suspendido' : 'activado'}`, 'ok');
        cargar();
    } catch (err) {
        aviso($('#mensaje'), textoError(err));
        b.disabled = false;
    }
}

async function verConsumo() {
    const mes = $('#form-mes').mes.value;
    try {
        const c = await api('GET', `/api/miembros/${consumoDe}/consumo` + consulta({ mes }));
        $('#consumo').innerHTML = fichas(c);
    } catch (err) {
        aviso($('#consumo'), textoError(err));
    }
}

async function abrirNuevo() {
    const form = $('#form-nuevo');
    $('#panel-nuevo').hidden = false;
    try {
        const campos = await camposCuerpo('POST', '/api/miembros', 'MemberCreateRequest');
        await construirFormulario(form, campos, { boton: 'Crear miembro' });
    } catch (err) {
        aviso(form, textoError(err));
    }
    $('#panel-nuevo').scrollIntoView({ behavior: 'smooth' });
}

async function crear(e) {
    e.preventDefault();
    const form = e.target;
    const resultado = form.querySelector('.resultado');
    try {
        const m = await api('POST', '/api/miembros', leerFormulario(form));
        aviso(resultado, `Miembro #${m.id} creado. Ya puede iniciar sesión como "${m.usuario ?? ''}".`, 'ok');
        form.reset();
        cargar();
    } catch (err) {
        aviso(resultado, textoError(err));
    }
}