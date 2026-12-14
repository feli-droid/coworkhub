// Sesión, llamadas a la API y utilidades compartidas por todas las páginas.

const CLAVE_TOKEN = 'coworkhub.token';
const CLAVE_SESION = 'coworkhub.sesion';
const STAFF = ['ADMIN', 'RECEPTIONIST'];

const ETIQUETAS = {
    ADMIN: 'Administrador', RECEPTIONIST: 'Recepción', MEMBER: 'Miembro',
    PENDING: 'Pendiente', CONFIRMED: 'Confirmada', COMPLETED: 'Completada', CANCELLED: 'Cancelada',
    ACTIVE: 'Activo', SUSPENDED: 'Suspendido',
    MEETING_ROOM: 'Sala de reuniones', PRIVATE_OFFICE: 'Oficina privada', DESK: 'Escritorio'
};

// ---------- Sesión (token en localStorage) ----------

const Sesion = {
    guardar(login) {
        localStorage.setItem(CLAVE_TOKEN, login.token);
        localStorage.setItem(CLAVE_SESION, JSON.stringify({
            usuario: login.usuario,
            rol: login.rol,
            miembroId: login.miembroId,
            expira: Date.now() + login.expiraEnSegundos * 1000
        }));
    },
    token() { return localStorage.getItem(CLAVE_TOKEN); },
    datos() {
        try { return JSON.parse(localStorage.getItem(CLAVE_SESION)); } catch { return null; }
    },
    activa() {
        const d = this.datos();
        return !!(this.token() && d && Date.now() < d.expira);
    },
    limpiar() {
        localStorage.removeItem(CLAVE_TOKEN);
        localStorage.removeItem(CLAVE_SESION);
    },
    cerrar() {
        this.limpiar();
        location.href = 'index.html';
    },
    esStaff() { return STAFF.includes(this.datos()?.rol); },
    esAdmin() { return this.datos()?.rol === 'ADMIN'; },

    /** Sin sesión válida vuelve al login; con un rol no permitido va a reservas. */
    exigir(...roles) {
        if (!this.activa()) { this.cerrar(); return null; }
        const d = this.datos();
        if (roles.length && !roles.includes(d.rol)) { location.href = 'reservas.html'; return null; }
        setTimeout(() => this.cerrar(), d.expira - Date.now());
        return d;
    }
};

// ---------- Llamadas HTTP ----------

/** fetch con el token. Lanza Error con el mensaje {"error","codigo"} del backend. */
async function api(metodo, url, cuerpo) {
    const headers = {};
    if (Sesion.token()) headers.Authorization = 'Bearer ' + Sesion.token();
    if (cuerpo !== undefined) headers['Content-Type'] = 'application/json';

    const resp = await fetch(url, {
        method: metodo,
        headers,
        body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo)
    });

    const texto = await resp.text();
    let datos = null;
    try { datos = texto ? JSON.parse(texto) : null; } catch { datos = null; }

    if (resp.status === 401 && url !== '/auth/login') Sesion.cerrar();

    if (!resp.ok) {
        const error = new Error(datos?.error ?? `Error ${resp.status}`);
        error.codigo = datos?.codigo;
        error.status = resp.status;
        throw error;
    }
    return datos;
}

function consulta(params) {
    const q = new URLSearchParams();
    for (const [k, v] of Object.entries(params)) {
        if (v === null || v === undefined || v === '') continue;
        if (Array.isArray(v)) v.forEach(x => q.append(k, x));
        else q.append(k, v);
    }
    const s = q.toString();
    return s ? '?' + s : '';
}

function lista(respuesta) {
    if (Array.isArray(respuesta)) return respuesta;
    return respuesta?.content ?? [];
}

// ---------- Rutas y formularios leídos de /v3/api-docs ----------

let especificacion;

function spec() {
    especificacion ??= fetch('/v3/api-docs').then(r => r.json());
    return especificacion;
}

function resolver(s, esquema) {
    if (!esquema) return {};
    if (esquema.$ref) return resolver(s, s.components?.schemas?.[esquema.$ref.split('/').pop()]);
    if (esquema.allOf?.length === 1) return resolver(s, esquema.allOf[0]);
    return esquema;
}

/** Campos del cuerpo JSON de un endpoint. dto = nombre del esquema por si el endpoint no lo trae. */
async function camposCuerpo(metodo, ruta, dto) {
    const s = await spec();
    const contenido = s.paths?.[ruta]?.[metodo.toLowerCase()]?.requestBody?.content;
    let esquema = resolver(s, contenido && Object.values(contenido)[0]?.schema);
    if (!esquema.properties && dto) esquema = resolver(s, s.components?.schemas?.[dto]);
    if (!esquema.properties) throw new Error(`No se encontró el formulario de ${metodo} ${ruta} en /v3/api-docs`);

    const requeridos = esquema.required ?? [];
    return Object.entries(esquema.properties).map(([nombre, sch]) => ({
        nombre, esquema: resolver(s, sch), requerido: requeridos.includes(nombre)
    }));
}

/** Parámetros ?query de un endpoint GET. */
async function camposConsulta(ruta) {
    const s = await spec();
    const op = s.paths?.[ruta]?.get;
    if (!op) throw new Error(`No se encontró GET ${ruta} en /v3/api-docs`);
    return (op.parameters ?? [])
        .filter(p => p.in === 'query')
        .map(p => ({ nombre: p.name, esquema: resolver(s, p.schema), requerido: !!p.required }));
}

/** Busca rutas como /api/reservas/{id}/confirmar y devuelve su método HTTP. */
async function rutaAccion(base, palabra, metodo) {
    const s = await spec();
    for (const [ruta, ops] of Object.entries(s.paths ?? {})) {
        if (!ruta.startsWith(base + '/{') || !ruta.includes('/' + palabra)) continue;
        const m = metodo ? metodo.toLowerCase() : ['patch', 'put', 'post'].find(x => ops[x]);
        if (m && ops[m]) return { metodo: m.toUpperCase(), plantilla: ruta };
    }
    throw new Error(`No existe en la API la acción ${base}/{id}/${palabra}…`);
}

async function ejecutarAccion(base, palabra, ids, cuerpo, metodo) {
    const r = await rutaAccion(base, palabra, metodo);
    let i = 0;
    const url = r.plantilla.replace(/\{[^}]+}/g, () => encodeURIComponent(ids[i++]));
    return api(r.metodo, url, cuerpo);
}

// Campos que se muestran como lista desplegable o casillas
const SELECTS = { sedeId: '/api/sedes', planId: '/api/planes', salaId: '/api/salas', servicioId: '/api/servicios-adicionales' };
const CASILLAS = { equipamientoIds: '/api/equipamientos' };

function etiqueta(nombre) {
    const especiales = {
        contrasena: 'Contraseña', direccion: 'Dirección', tarifaHora: 'Tarifa por hora',
        sedeNombre: 'Sede', planNombre: 'Plan', salaNombre: 'Sala', miembroNombre: 'Miembro'
    };
    if (especiales[nombre]) return especiales[nombre];
    const t = nombre.replace(/Ids?$/, '').replace(/([A-Z])/g, ' $1').toLowerCase();
    return t.charAt(0).toUpperCase() + t.slice(1);
}

function tipoCampo({ nombre, esquema }) {
    if (CASILLAS[nombre]) return 'casillas';
    if (SELECTS[nombre]) return 'select';
    if (esquema.enum) return 'enum';
    if (esquema.type === 'boolean') return 'boolean';
    if (esquema.type === 'integer') return 'integer';
    if (esquema.type === 'number') return 'number';
    if (esquema.format === 'date') return 'date';
    if (esquema.format === 'date-time') return 'datetime-local';
    if (['time', 'partial-time'].includes(esquema.format) || /^hora|Hora|^inicio$|^fin$/.test(nombre)) return 'time';
    if (/contrasena|password/i.test(nombre)) return 'password';
    if (/email/i.test(nombre)) return 'email';
    return 'text';
}

/** Arma los inputs de un formulario a partir de la lista de campos. */
async function construirFormulario(form, campos, { boton = 'Guardar', valores = {} } = {}) {
    const partes = [];
    for (const c of campos) {
        c.tipo = tipoCampo(c);
        const req = c.requerido ? 'required' : '';
        const v = valores[c.nombre] ?? '';
        let control;

        switch (c.tipo) {
            case 'select': {
                const opciones = lista(await api('GET', SELECTS[c.nombre]));
                control = `<select name="${c.nombre}" ${req}>
                    <option value="">${c.requerido ? 'Seleccione…' : 'Cualquiera'}</option>
                    ${opciones.map(o => `<option value="${o.id}" ${o.id == v ? 'selected' : ''}>${esc(o.nombre ?? o.nombreCompleto ?? o.id)}</option>`).join('')}
                </select>`;
                break;
            }
            case 'casillas': {
                const opciones = lista(await api('GET', CASILLAS[c.nombre]));
                const marcados = Array.isArray(v) ? v.map(Number) : [];
                control = `<div class="casillas">${opciones.map(o => `
                    <label><input type="checkbox" name="${c.nombre}" value="${o.id}" ${marcados.includes(o.id) ? 'checked' : ''}> ${esc(o.nombre)}</label>`).join('')}
                </div>`;
                break;
            }
            case 'enum':
                control = `<select name="${c.nombre}" ${req}>
                    <option value="">${c.requerido ? 'Seleccione…' : 'Cualquiera'}</option>
                    ${c.esquema.enum.map(e => `<option value="${e}" ${e === v ? 'selected' : ''}>${esc(ETIQUETAS[e] ?? e)}</option>`).join('')}
                </select>`;
                break;
            case 'boolean':
                control = `<label class="interruptor"><input type="checkbox" name="${c.nombre}" ${v === false ? '' : 'checked'}> Sí</label>`;
                break;
            case 'integer':
                control = `<input type="number" name="${c.nombre}" step="1" min="0" value="${esc(v)}" ${req}>`;
                break;
            case 'number':
                control = `<input type="number" name="${c.nombre}" step="0.01" min="0" value="${esc(v)}" ${req}>`;
                break;
            case 'time':
                control = `<input type="time" name="${c.nombre}" value="${esc(String(v).slice(0, 5))}" ${req}>`;
                break;
            case 'datetime-local':
                control = `<input type="datetime-local" name="${c.nombre}" value="${esc(String(v).slice(0, 16))}" ${req}>`;
                break;
            default:
                control = `<input type="${c.tipo}" name="${c.nombre}" value="${esc(v)}" ${req}>`;
        }
        const ancho = c.tipo === 'casillas' ? ' campo-ancho' : '';
        partes.push(`<label class="campo${ancho}"><span>${etiqueta(c.nombre)}${c.requerido ? ' *' : ''}</span>${control}</label>`);
    }
    form.innerHTML = `<div class="rejilla">${partes.join('')}</div>
        <div class="acciones"><button type="submit">${boton}</button></div>
        <div class="resultado"></div>`;
    form.campos = campos;
}

/** Lee el formulario con los tipos correctos (números, listas, booleanos). */
function leerFormulario(form) {
    const datos = {};
    for (const c of form.campos) {
        if (c.tipo === 'casillas') {
            datos[c.nombre] = [...form.querySelectorAll(`[name="${c.nombre}"]:checked`)].map(x => Number(x.value));
            continue;
        }
        const el = form.querySelector(`[name="${c.nombre}"]`);
        if (c.tipo === 'boolean') { datos[c.nombre] = el.checked; continue; }
        const v = el.value.trim();
        if (v === '') continue;
        if (['integer', 'number', 'select'].includes(c.tipo)) datos[c.nombre] = Number(v);
        else if (c.tipo === 'datetime-local') datos[c.nombre] = v.length === 16 ? v + ':00' : v;
        else datos[c.nombre] = v;
    }
    return datos;
}

// ---------- Utilidades de pantalla ----------

const $ = (selector, raiz = document) => raiz.querySelector(selector);

function esc(v) {
    return String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

/** Primer campo con valor entre varios nombres posibles. */
function val(obj, ...claves) {
    for (const c of claves) if (obj?.[c] !== undefined && obj[c] !== null) return obj[c];
    return null;
}

function nombreDe(v) {
    if (v === null || v === undefined) return '—';
    if (Array.isArray(v)) return v.map(nombreDe).join(', ') || '—';
    if (typeof v === 'object') return v.nombre ?? v.nombreCompleto ?? v.id ?? '—';
    return v;
}

const formatoDinero = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });

function dinero(n) {
    return n === null || n === undefined ? '—' : formatoDinero.format(n);
}

function fechaHora(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    return isNaN(d) ? iso : d.toLocaleString('es-CO', { dateStyle: 'medium', timeStyle: 'short' });
}

function hoy() {
    const d = new Date();
    return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}

function estado(codigo) {
    return `<span class="estado estado-${esc(codigo)}">${esc(ETIQUETAS[codigo] ?? codigo)}</span>`;
}

/** Valor de una celda según el nombre del campo. */
function celda(clave, v) {
    if (v === null || v === undefined) return '—';
    if (typeof v === 'boolean') return v ? 'Sí' : 'No';
    if (Array.isArray(v) || typeof v === 'object') return esc(nombreDe(v));
    if (/costo|tarifa|precio|cargo|total/i.test(clave)) return dinero(v);
    if (/^estado$/i.test(clave)) return estado(v);
    if (ETIQUETAS[v]) return esc(ETIQUETAS[v]);
    if (/^(inicio|fin)$/.test(clave)) return esc(fechaHora(v));
    return esc(v);
}

function textoError(e) {
    return e.codigo ? `${e.message} (${e.codigo})` : e.message;
}

function aviso(contenedor, texto, tipo = 'error') {
    contenedor.innerHTML = texto ? `<div class="aviso aviso-${tipo}">${esc(texto)}</div>` : '';
}

/** Tabla HTML. columnas = [{ titulo, html: fila => '...' }] */
function tabla(filas, columnas) {
    if (!filas.length) return '<p class="vacio">No hay registros.</p>';
    return `<div class="tabla-scroll"><table>
        <thead><tr>${columnas.map(c => `<th>${c.titulo}</th>`).join('')}</tr></thead>
        <tbody>${filas.map(f => `<tr>${columnas.map(c => `<td>${c.html(f)}</td>`).join('')}</tr>`).join('')}</tbody>
    </table></div>`;
}

/** Tarjetas clave/valor, por ejemplo para el consumo del mes. */
function fichas(obj) {
    return `<div class="fichas">${Object.entries(obj ?? {})
        .filter(([, v]) => v === null || typeof v !== 'object')
        .map(([k, v]) => `<div class="ficha"><span>${etiqueta(k)}</span><strong>${celda(k, v)}</strong></div>`)
        .join('')}</div>`;
}

/** Barra superior con el menú según el rol. */
function barra(activa) {
    const s = Sesion.datos();
    const enlaces = [
        ['disponibilidad.html', 'Disponibilidad', true],
        ['reservas.html', s.rol === 'MEMBER' ? 'Mis reservas' : 'Reservas', true],
        ['miembros.html', 'Miembros', Sesion.esStaff()],
        ['catalogos.html', 'Catálogos', true]
    ];
    $('#barra').innerHTML = `
        <a class="marca" href="reservas.html">CoWorkHub</a>
        <nav>${enlaces.filter(e => e[2]).map(([href, texto]) =>
        `<a href="${href}" class="${href === activa ? 'activo' : ''}">${texto}</a>`).join('')}</nav>
        <div class="usuario">
            <span>${esc(s.usuario)} · ${esc(ETIQUETAS[s.rol] ?? s.rol)}</span>
            <button type="button" class="btn-sec" id="salir">Salir</button>
        </div>`;
    $('#salir').onclick = () => Sesion.cerrar();
}