package hn.unah.hotelvistamar.config;

import hn.unah.hotelvistamar.repository.UsuarioRepository;
import hn.unah.hotelvistamar.service.BitacoraService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

/** Al iniciar sesión guarda la fecha del último acceso y registra el LOGIN en la bitácora (RF-21). */
@Component
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UsuarioRepository usuarios;
    private final BitacoraService bitacora;

    public LoginSuccessHandler(UsuarioRepository usuarios, BitacoraService bitacora) {
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        setDefaultTargetUrl("/");
        setAlwaysUseDefaultTargetUrl(false);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        usuarios.findByUsername(authentication.getName()).ifPresent(u -> {
            u.setUltimoAcceso(LocalDateTime.now());
            usuarios.save(u);
            bitacora.registrar(u.getId(), "LOGIN", null, null, "Inicio de sesión desde " + request.getRemoteAddr());
        });
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
