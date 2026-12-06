/* Hotel Vista Mar · comportamiento común de las pantallas (sin librerías aparte de Bootstrap) */
(function () {
    'use strict';

    // Los mensajes de éxito se ocultan solos después de unos segundos; los de error se quedan hasta cerrarlos.
    document.querySelectorAll('.alert-success.alert-dismissible').forEach(function (alerta) {
        setTimeout(function () {
            if (window.bootstrap && document.body.contains(alerta)) bootstrap.Alert.getOrCreateInstance(alerta).close();
        }, 7000);
    });

    // Ayudas emergentes en los botones que solo tienen ícono (atributo title)
    if (window.bootstrap) {
        document.querySelectorAll('[data-bs-toggle="tooltip"], .btn[title]').forEach(function (el) {
            bootstrap.Tooltip.getOrCreateInstance(el);
        });
    }

    // Fotos: si el archivo no existe se muestra la imagen de respaldo (data-respaldo)
    function respaldo(img) {
        const r = img.getAttribute('data-respaldo');
        if (r && img.getAttribute('src') !== r) img.setAttribute('src', r);
    }
    document.addEventListener('error', function (e) {
        if (e.target instanceof HTMLImageElement && e.target.hasAttribute('data-respaldo')) respaldo(e.target);
    }, true);
    document.querySelectorAll('img[data-respaldo]').forEach(function (img) {
        if (img.complete && img.naturalWidth === 0) respaldo(img);
    });

    // ------------------------------------------------------------------ Confirmaciones y formularios
    // Confirmación con ventana propia del sistema (en lugar del cuadro del navegador).
    // Uso: <form method="post" data-confirmar="¿Cancelar la reservación?"> … </form>
    const PELIGRO = /(eliminar|anular|cancelar|quitar|retirar|no se presentó|cerrar el turno)/i;
    let modal = null;

    function ventanaConfirmar() {
        if (modal) return modal;
        const div = document.createElement('div');
        div.className = 'modal fade';
        div.tabIndex = -1;
        div.setAttribute('aria-hidden', 'true');
        div.innerHTML =
            '<div class="modal-dialog modal-dialog-centered">' +
            '  <div class="modal-content hvm-modal">' +
            '    <div class="modal-body text-center p-4">' +
            '      <div class="hvm-modal-icono mb-3"><i class="bi bi-question-lg"></i></div>' +
            '      <h2 class="h5 fw-bold mb-2">¿Está seguro?</h2>' +
            '      <p class="text-muted mb-4 hvm-modal-texto"></p>' +
            '      <div class="d-flex justify-content-center gap-2">' +
            '        <button type="button" class="btn btn-light rounded-pill px-4" data-bs-dismiss="modal">No, regresar</button>' +
            '        <button type="button" class="btn rounded-pill px-4 hvm-modal-si">Sí, continuar</button>' +
            '      </div>' +
            '    </div>' +
            '  </div>' +
            '</div>';
        document.body.appendChild(div);
        modal = { el: div, bs: new bootstrap.Modal(div), formulario: null, boton: null };
        div.querySelector('.hvm-modal-si').addEventListener('click', function () {
            const f = modal.formulario;
            modal.bs.hide();
            if (f) {
                f.dataset.confirmado = 'si';
                if (f.requestSubmit) f.requestSubmit(modal.boton || undefined); else f.submit();
            }
        });
        return modal;
    }

    document.addEventListener('submit', function (e) {
        const f = e.target;
        if (!(f instanceof HTMLFormElement)) return;

        // 1) confirmación
        if (f.dataset.confirmar && f.dataset.confirmado !== 'si' && window.bootstrap) {
            e.preventDefault();
            const m = ventanaConfirmar();
            const peligro = PELIGRO.test(f.dataset.confirmar);
            m.formulario = f;
            m.boton = e.submitter || null;
            m.el.querySelector('h2').textContent = f.dataset.confirmar.indexOf('?') >= 0 ? f.dataset.confirmar.split('?')[0] + '?' : '¿Está seguro?';
            m.el.querySelector('.hvm-modal-texto').textContent = f.dataset.confirmar.indexOf('?') >= 0
                ? (f.dataset.confirmar.split('?')[1] || '').trim() || 'Confirme para continuar.'
                : f.dataset.confirmar;
            const si = m.el.querySelector('.hvm-modal-si');
            si.className = 'btn rounded-pill px-4 hvm-modal-si ' + (peligro ? 'hvm-btn-danger' : 'hvm-btn-primary');
            m.el.querySelector('.hvm-modal-icono').className = 'hvm-modal-icono mb-3 ' + (peligro ? 'peligro' : '');
            m.bs.show();
            return;
        }
        delete f.dataset.confirmado;

        // 2) evitar doble envío (por ejemplo, dos clics en "Cobrar" = dos facturas)
        if ((f.method || '').toLowerCase() === 'post') {
            const boton = e.submitter;
            setTimeout(function () {
                f.querySelectorAll('button[type="submit"]:not([disabled]), button:not([type]):not([disabled])').forEach(function (b) {
                    b.disabled = true;
                    b.dataset.hvmEnviando = 'si';
                });
                if (boton && !boton.querySelector('.spinner-border')) {
                    boton.insertAdjacentHTML('afterbegin', '<span class="spinner-border spinner-border-sm me-1" aria-hidden="true"></span>');
                }
            }, 0);
        }
    });

    // Si el usuario regresa con el botón Atrás, los botones vuelven a estar disponibles
    window.addEventListener('pageshow', function (e) {
        if (!e.persisted) return;
        document.querySelectorAll('button[data-hvm-enviando]').forEach(function (b) {
            b.disabled = false;
            delete b.dataset.hvmEnviando;
            const s = b.querySelector('.spinner-border');
            if (s) s.remove();
        });
    });
})();
