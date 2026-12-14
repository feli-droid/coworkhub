if (Sesion.activa()) location.href = 'reservas.html';

const form = $('#form-login');

form.addEventListener('submit', async e => {
    e.preventDefault();
    const boton = form.querySelector('button[type="submit"]');
    boton.disabled = true;
    aviso($('#mensaje'), '');
    Sesion.limpiar();
    try {
        const login = await api('POST', '/auth/login', {
            usuario: form.usuario.value,
            contrasena: form.contrasena.value
        });
        Sesion.guardar(login);
        location.href = 'reservas.html';
    } catch (err) {
        aviso($('#mensaje'), textoError(err));
    } finally {
        boton.disabled = false;
    }
});

document.querySelectorAll('[data-usuario]').forEach(b => b.addEventListener('click', () => {
    form.usuario.value = b.dataset.usuario;
    form.contrasena.value = b.dataset.clave;
}));