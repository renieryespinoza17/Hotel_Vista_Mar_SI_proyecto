package hn.unah.hotelvistamar.config;

import hn.unah.hotelvistamar.repository.UsuarioRepository;
import hn.unah.hotelvistamar.service.BitacoraService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

/** RF-21 · Registra en la bitácora cuando un usuario cierra sesión. */
@Component
public class LogoutBitacoraHandler implements LogoutHandler {

    private final UsuarioRepository usuarios;
    private final BitacoraService bitacora;

    public LogoutBitacoraHandler(UsuarioRepository usuarios, BitacoraService bitacora) {
        this.usuarios = usuarios;
        this.bitacora = bitacora;
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication == null) return;
        usuarios.findByUsername(authentication.getName())
                .ifPresent(u -> bitacora.registrar(u.getId(), "LOGOUT", null, null, "Cierre de sesión"));
    }
}
