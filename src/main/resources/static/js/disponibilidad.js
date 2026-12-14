const sesion = Sesion.exigir();
let ultimaBusqueda = {};
let salaElegida = null;

if (sesion) iniciar();

async function iniciar() {
    barra('disponibilidad.html');
    const formBuscar = $('#form-buscar');
    try {
        const campos = await camposConsulta('/api/disponibilidad');
        await construirFormulario(formBuscar, campos, { boton: 'Buscar', valores: { fecha: hoy() } });
    } catch (err) {
        aviso(formBuscar, textoError(err));
        return;
    }
    formBuscar.addEventListener('submit', buscar);
    $('#form-reserva').addEventListener('submit', reservar);
    $('#cerrar-reserva').onclick = () => { $('#panel-reserva').hidden = true; };
    $('#tabla-salas').addEventListener('click', e => {
        const b = e.target.closest('[data-reservar]');
        if (b) abrirReserva(JSON.parse(b.dataset.reservar));
    });
    await prepararReserva();
}

async function buscar(e) {
    e.preventDefault();
    const form = e.target;
    const resultado = form.querySelector('.resultado');
    aviso(resultado, '');
    ultimaBusqueda = leerFormulario(form);
    try {
        const salas = lista(await api('GET', '/api/disponibilidad' + consulta(ultimaBusqueda)));
        $('#resultados').hidden = false;
        $('#tabla-salas').innerHTML = salas.length ? tabla(salas, [
            { titulo: 'Sala', html: s => `<strong>${esc(s.nombre)}</strong>` },
            { titulo: 'Sede', html: s => esc(val(s, 'sedeNombre', 'sede') ?? '—') },
            { titulo: 'Tipo', html: s => esc(ETIQUETAS[s.tipo] ?? s.tipo) },
            { titulo: 'Capacidad', html: s => esc(s.capacidad) },
            { titulo: 'Tarifa/hora', html: s => dinero(s.tarifaHora) },
            { titulo: 'Equipamiento', html: s => esc(nombreDe(s.equipamiento)) },
            { titulo: '', html: s => `<button type="button" class="btn-mini" data-reservar='${esc(JSON.stringify({ id: s.id, nombre: s.nombre, capacidad: s.capacidad }))}'>Reservar</button>` }
        ]) : '<p class="vacio">No hay salas libres con esos filtros.</p>';
    } catch (err) {
        aviso(resultado, textoError(err));
    }
}

function horaDe(v) {
    if (!v) return '';
    const s = String(v);
    return s.includes('T') ? s.split('T')[1].slice(0, 5) : s.slice(0, 5);
}

function abrirReserva(sala) {
    salaElegida = sala;
    const form = $('#form-reserva');
    const b = ultimaBusqueda;
    const inicio = Object.entries(b).find(([k]) => /inicio|desde/i.test(k))?.[1];
    const fin = Object.entries(b).find(([k]) => /fin|hasta/i.test(k))?.[1];

    $('#sala-elegida').textContent = `${sala.nombre} (capacidad ${sala.capacidad})`;
    form.fecha.value = b.fecha ?? (String(inicio ?? '').includes('T') ? inicio.slice(0, 10) : hoy());
    form.horaInicio.value = horaDe(inicio);
    form.horaFin.value = horaDe(fin);
    form.asistentes.value = b.capacidad ?? 1;
    aviso($('#msg-reserva'), '');
    $('#panel-reserva').hidden = false;
    $('#panel-reserva').scrollIntoView({ behavior: 'smooth' });
}

async function prepararReserva() {
    const form = $('#form-reserva');

    if (Sesion.esStaff()) {
        const miembros = lista(await api('GET', '/api/miembros'));
        form.miembroId.required = true;
        form.miembroId.innerHTML = '<option value="">Seleccione…</option>' + miembros
            .filter(m => m.estado !== 'SUSPENDED')
            .map(m => `<option value="${m.id}">${esc(m.nombreCompleto)} · ${esc(m.documento ?? '')}</option>`)
            .join('');
    } else {
        $('#campo-miembro').hidden = true;
    }

    const servicios = lista(await api('GET', '/api/servicios-adicionales'));
    $('#lista-servicios').innerHTML = servicios.map(s => `
        <div class="servicio">
            <span>${esc(s.nombre)} · ${dinero(val(s, 'precioUnitario', 'precio'))}</span>
            <input type="number" min="0" value="0" data-servicio="${s.id}">
        </div>`).join('') || '<p class="vacio">No hay servicios.</p>';
}

async function reservar(e) {
    e.preventDefault();
    const form = e.target;
    const boton = form.querySelector('button[type="submit"]');
    const servicios = [...document.querySelectorAll('[data-servicio]')]
        .map(i => ({ servicioId: Number(i.dataset.servicio), cantidad: Number(i.value) }))
        .filter(s => s.cantidad > 0);

    const cuerpo = {
        salaId: salaElegida.id,
        miembroId: Sesion.esStaff() ? Number(form.miembroId.value) : sesion.miembroId,
        inicio: `${form.fecha.value}T${form.horaInicio.value.slice(0, 5)}:00`,
        fin: `${form.fecha.value}T${form.horaFin.value.slice(0, 5)}:00`,
        asistentes: Number(form.asistentes.value),
        servicios
    };

    boton.disabled = true;
    try {
        const r = await api('POST', '/api/reservas', cuerpo);
        $('#msg-reserva').innerHTML = `<div class="aviso aviso-ok">
            Reserva #${esc(r.id)} creada · ${estado(r.estado)} · Total ${dinero(val(r, 'costoTotal', 'total'))}.
            <a href="reservas.html">Ver reservas</a></div>`;
    } catch (err) {
        aviso($('#msg-reserva'), textoError(err));
    } finally {
        boton.disabled = false;
    }
}