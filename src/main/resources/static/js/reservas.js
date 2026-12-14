const sesion = Sesion.exigir();
const PALABRAS = { confirmar: 'confirm', completar: 'complet', cancelar: 'cancel' };
let servicios = [];
let detalleId = null;

if (sesion) iniciar();

async function iniciar() {
    barra('reservas.html');
    $('#titulo').textContent = Sesion.esStaff() ? 'Reservas' : 'Mis reservas';

    if (Sesion.esStaff()) {
        await prepararFiltros();
    } else {
        cargarConsumo();
    }
    servicios = lista(await api('GET', '/api/servicios-adicionales').catch(() => []));

    $('#tabla').addEventListener('click', accionTabla);
    $('#detalle').addEventListener('click', accionDetalle);
    $('#detalle').addEventListener('submit', agregarServicio);
    cargar();
}

async function prepararFiltros() {
    const form = $('#form-filtros');
    const [miembros, salas] = await Promise.all([api('GET', '/api/miembros'), api('GET', '/api/salas')]);
    form.miembroId.innerHTML += lista(miembros).map(m => `<option value="${m.id}">${esc(m.nombreCompleto)}</option>`).join('');
    form.salaId.innerHTML += lista(salas).map(s => `<option value="${s.id}">${esc(s.nombre)}</option>`).join('');
    form.addEventListener('submit', e => { e.preventDefault(); cargar(); });
    form.addEventListener('reset', () => setTimeout(cargar));
    $('#panel-filtros').hidden = false;
}

function filtros() {
    if (!Sesion.esStaff()) return { miembroId: sesion.miembroId };
    const f = $('#form-filtros');
    return { miembroId: f.miembroId.value, salaId: f.salaId.value, fecha: f.fecha.value, estado: f.estado.value };
}

async function cargarConsumo() {
    $('#panel-consumo').hidden = false;
    try {
        const c = await api('GET', `/api/miembros/${sesion.miembroId}/consumo`);
        $('#consumo').innerHTML = fichas(c);
    } catch (err) {
        aviso($('#consumo'), textoError(err));
    }
}

async function cargar() {
    try {
        const reservas = lista(await api('GET', '/api/reservas' + consulta(filtros())));
        const columnas = [
            { titulo: '#', html: r => esc(r.id) },
            { titulo: 'Sala', html: r => `${esc(nombreDe(val(r, 'salaNombre', 'sala')))}<br><small>${esc(nombreDe(val(r, 'sedeNombre', 'sede')))}</small>` },
            { titulo: 'Inicio', html: r => esc(fechaHora(r.inicio)) },
            { titulo: 'Fin', html: r => esc(fechaHora(r.fin)) },
            { titulo: 'Asist.', html: r => esc(r.asistentes) },
            { titulo: 'Estado', html: r => estado(r.estado) },
            { titulo: 'Total', html: r => dinero(val(r, 'costoTotal', 'total')) },
            { titulo: 'Acciones', html: botones }
        ];
        if (Sesion.esStaff()) {
            columnas.splice(2, 0, { titulo: 'Miembro', html: r => esc(nombreDe(val(r, 'miembroNombre', 'miembro'))) });
        }
        $('#tabla').innerHTML = tabla(reservas, columnas);
    } catch (err) {
        aviso($('#mensaje'), textoError(err));
    }
}

function botones(r) {
    const b = [`<button type="button" class="btn-sec btn-mini" data-accion="ver" data-id="${r.id}">Ver</button>`];
    if (Sesion.esStaff() && r.estado === 'PENDING') b.push(`<button type="button" class="btn-mini" data-accion="confirmar" data-id="${r.id}">Confirmar</button>`);
    if (Sesion.esStaff() && r.estado === 'CONFIRMED') b.push(`<button type="button" class="btn-mini" data-accion="completar" data-id="${r.id}">Completar</button>`);
    if (['PENDING', 'CONFIRMED'].includes(r.estado)) b.push(`<button type="button" class="btn-peligro btn-mini" data-accion="cancelar" data-id="${r.id}">Cancelar</button>`);
    return `<div class="acciones">${b.join('')}</div>`;
}

async function accionTabla(e) {
    const b = e.target.closest('button[data-accion]');
    if (!b) return;
    const { id, accion } = b.dataset;
    if (accion === 'ver') return verDetalle(id);
    if (accion === 'cancelar' && !confirm(`¿Cancelar la reserva #${id}?\nCon menos de 24 h se cobra el 50 % del costo de la sala.`)) return;

    b.disabled = true;
    try {
        const r = await ejecutarAccion('/api/reservas', PALABRAS[accion], [id]);
        const cargo = val(r, 'cargoCancelacion', 'penalizacion', 'multa');
        const extra = accion === 'cancelar' ? ` · Cargo por cancelación: ${dinero(cargo ?? 0)}` : '';
        aviso($('#mensaje'), `Reserva #${id}: ${ETIQUETAS[r?.estado] ?? 'actualizada'}${extra}`, 'ok');
        await cargar();
        if (detalleId == id) verDetalle(id);
        if (!Sesion.esStaff()) cargarConsumo();
    } catch (err) {
        aviso($('#mensaje'), textoError(err));
        b.disabled = false;
    }
}

async function verDetalle(id) {
    detalleId = id;
    const panel = $('#panel-detalle');
    panel.hidden = false;
    try {
        const r = await api('GET', `/api/reservas/${id}`);
        const items = val(r, 'servicios', 'items') ?? [];
        const editable = r.estado === 'PENDING';

        $('#detalle-titulo').innerHTML = `Reserva #${esc(r.id)} ${estado(r.estado)}`;
        $('#detalle').innerHTML = `
            <div class="fichas">
                <div class="ficha"><span>Sala</span><strong>${esc(nombreDe(val(r, 'salaNombre', 'sala')))}</strong></div>
                <div class="ficha"><span>Miembro</span><strong>${esc(nombreDe(val(r, 'miembroNombre', 'miembro')))}</strong></div>
                <div class="ficha"><span>Inicio</span><strong>${esc(fechaHora(r.inicio))}</strong></div>
                <div class="ficha"><span>Fin</span><strong>${esc(fechaHora(r.fin))}</strong></div>
                <div class="ficha"><span>Asistentes</span><strong>${esc(r.asistentes)}</strong></div>
                <div class="ficha"><span>Costo sala</span><strong>${dinero(val(r, 'costoSala'))}</strong></div>
                <div class="ficha"><span>Costo servicios</span><strong>${dinero(val(r, 'costoServicios'))}</strong></div>
                <div class="ficha"><span>Total</span><strong>${dinero(val(r, 'costoTotal', 'total'))}</strong></div>
                <div class="ficha"><span>Cargo cancelación</span><strong>${dinero(val(r, 'cargoCancelacion', 'penalizacion', 'multa') ?? 0)}</strong></div>
            </div>

            <h3>Servicios</h3>
            ${tabla(items, [
            { titulo: 'Servicio', html: it => esc(nombreDe(val(it, 'servicioNombre', 'nombre', 'servicio'))) },
            { titulo: 'Cantidad', html: it => esc(it.cantidad) },
            { titulo: 'Precio unitario', html: it => dinero(val(it, 'precioUnitario', 'precioAplicado', 'precioUnitarioAplicado')) },
            { titulo: 'Subtotal', html: it => dinero(val(it, 'subtotal') ?? (val(it, 'precioUnitario', 'precioAplicado', 'precioUnitarioAplicado') ?? 0) * it.cantidad) },
            { titulo: '', html: it => editable ? `<button type="button" class="btn-peligro btn-mini" data-quitar="${val(it, 'servicioId') ?? it.servicio?.id}">Quitar</button>` : '' }
        ])}

            ${editable ? `
            <form id="form-servicio">
                <h3>Agregar servicio</h3>
                <div class="rejilla">
                    <label class="campo"><span>Servicio</span>
                        <select name="servicioId" required>${servicios.map(s => `<option value="${s.id}">${esc(s.nombre)}</option>`).join('')}</select>
                    </label>
                    <label class="campo"><span>Cantidad</span><input type="number" name="cantidad" min="1" value="1" required></label>
                </div>
                <div class="acciones"><button type="submit">Agregar</button></div>
            </form>` : '<p class="ayuda">Los servicios solo se modifican mientras la reserva está pendiente.</p>'}
            <div id="msg-detalle"></div>`;
        panel.scrollIntoView({ behavior: 'smooth' });
    } catch (err) {
        aviso($('#detalle'), textoError(err));
    }
}

async function agregarServicio(e) {
    if (e.target.id !== 'form-servicio') return;
    e.preventDefault();
    const f = e.target;
    try {
        await ejecutarAccion('/api/reservas', 'servicios', [detalleId],
            { servicioId: Number(f.servicioId.value), cantidad: Number(f.cantidad.value) }, 'POST');
        await verDetalle(detalleId);
        cargar();
    } catch (err) {
        aviso($('#msg-detalle'), textoError(err));
    }
}

async function accionDetalle(e) {
    const b = e.target.closest('[data-quitar]');
    if (!b) return;
    try {
        await ejecutarAccion('/api/reservas', 'servicios', [detalleId, b.dataset.quitar], undefined, 'DELETE');
        await verDetalle(detalleId);
        cargar();
    } catch (err) {
        aviso($('#msg-detalle'), textoError(err));
    }
}