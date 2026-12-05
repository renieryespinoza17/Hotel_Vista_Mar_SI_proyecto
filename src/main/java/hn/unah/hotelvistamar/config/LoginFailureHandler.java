package hn.unah.hotelvistamar.config;

import hn.unah.hotelvistamar.repository.UsuarioRepository;
import hn.unah.hotelvistamar.service.BitacoraService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Credenciales incorrectas: niega el acceso y, si el usuario existe, deja el intento en la bitácora. */
@Component
public class LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private final UsuarioRepository usuarios;
    private final BitacoraService bitacora;

    public LoginFailureHandler(UsuarioRepository usuarios, BitacoraService bitacora) {
        this.usuarios = usuarios;
        this.bitacora = bitacora;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {
        String username = request.getParameter("username");
        if (username != null) {
            usuarios.findByUsername(username.trim()).ifPresent(u ->
                    bitacora.registrar(u.getId(), "LOGIN_FALLIDO", null, null, "Intento fallido desde " + request.getRemoteAddr()));
        }
        String destino = (exception instanceof DisabledException) ? "/login?inactivo" : "/login?error";
        getRedirectStrategy().sendRedirect(request, response, destino);
    }
}
