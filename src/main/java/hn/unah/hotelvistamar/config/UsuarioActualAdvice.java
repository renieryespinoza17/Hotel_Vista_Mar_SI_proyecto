package hn.unah.hotelvistamar.config;

import hn.unah.hotelvistamar.model.Usuario;
import hn.unah.hotelvistamar.repository.UsuarioRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import jakarta.servlet.http.HttpServletRequest;

/** Pone en todas las vistas el usuario que inició sesión (nombre y rol para la barra superior). */
@ControllerAdvice
public class UsuarioActualAdvice {

    private final UsuarioRepository usuarios;

    public UsuarioActualAdvice(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    /** Ruta actual, para marcar en el menú la opción activa (Thymeleaf 3.1 ya no expone #request). */
    @ModelAttribute("rutaActual")
    public String rutaActual(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return usuarios.findByUsername(auth.getName()).orElse(null);
    }
}
