package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.model.Usuario;
import hn.unah.hotelvistamar.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Datos del usuario que tiene la sesión abierta. */
@Service
public class SesionService {

    private final UsuarioRepository usuarios;

    public SesionService(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public Usuario usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            throw new IllegalStateException("No hay sesión iniciada");
        }
        return usuarios.findByUsername(auth.getName())
                .orElseThrow(() -> new IllegalStateException("El usuario de la sesión no existe"));
    }

    public Integer idUsuarioActual() {
        return usuarioActual().getId();
    }
}
