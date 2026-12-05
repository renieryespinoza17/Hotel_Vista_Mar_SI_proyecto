package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.UsuarioForm;
import hn.unah.hotelvistamar.model.Rol;
import hn.unah.hotelvistamar.model.Usuario;
import hn.unah.hotelvistamar.repository.RolRepository;
import hn.unah.hotelvistamar.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestión de usuarios y roles (RF-02). Solo el administrador entra a este módulo. */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder encoder;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public UsuarioService(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder encoder,
                          BitacoraService bitacora, SesionService sesion) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.encoder = encoder;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    public List<Usuario> listar() {
        return usuarios.findAllByOrderByNombreCompletoAsc();
    }

    public List<Rol> roles() {
        return roles.findAll();
    }

    public Usuario buscar(Integer id) {
        return usuarios.findById(id).orElseThrow(() -> new ReglaNegocioException("El usuario no existe."));
    }

    public UsuarioForm aFormulario(Usuario u) {
        UsuarioForm f = new UsuarioForm();
        f.setId(u.getId());
        f.setUsername(u.getUsername());
        f.setNombreCompleto(u.getNombreCompleto());
        f.setCorreo(u.getCorreo());
        f.setIdRol(u.getRol().getId());
        f.setActivo(Boolean.TRUE.equals(u.getActivo()));
        return f;
    }

    @Transactional
    public Usuario guardar(UsuarioForm f) {
        boolean nuevo = f.getId() == null;
        Usuario actual = sesion.usuarioActual();
        String username = f.getUsername().trim().toLowerCase();
        String correo = Textos.vacio(f.getCorreo()) ? null : f.getCorreo().trim().toLowerCase();

        usuarios.findByUsername(username).ifPresent(otro -> {
            if (nuevo || !otro.getId().equals(f.getId()))
                throw new ReglaNegocioException("username", "Ya existe un usuario con ese nombre de usuario.");
        });
        if (correo != null) {
            usuarios.findByCorreoIgnoreCase(correo).ifPresent(otro -> {
                if (nuevo || !otro.getId().equals(f.getId()))
                    throw new ReglaNegocioException("correo", "Ese correo ya está asignado a otro usuario.");
            });
        }
        validarPassword(f, nuevo);

        Rol rol = roles.findById(f.getIdRol())
                .orElseThrow(() -> new ReglaNegocioException("idRol", "Seleccione un rol válido."));
        Usuario u = nuevo ? new Usuario() : buscar(f.getId());

        // El administrador no puede bloquearse ni quitarse el rol a sí mismo
        if (!nuevo && u.getId().equals(actual.getId())) {
            if (!f.isActivo())
                throw new ReglaNegocioException("activo", "No puede desactivar su propia cuenta.");
            if (!Rol.ADMINISTRADOR.equals(rol.getNombre()))
                throw new ReglaNegocioException("idRol", "No puede quitarse el rol de Administrador.");
        }

        u.setUsername(username);
        u.setNombreCompleto(Textos.limpiar(f.getNombreCompleto()));
        u.setCorreo(correo);
        u.setRol(rol);
        u.setActivo(f.isActivo());
        if (!Textos.vacio(f.getPassword())) {
            u.setPasswordHash(encoder.encode(f.getPassword()));
        }
        u = usuarios.save(u);
        bitacora.registrar(actual.getId(), nuevo ? "CREAR" : "MODIFICAR", "usuario", u.getId(),
                (nuevo ? "Usuario creado: " : "Usuario modificado: ") + u.getUsername() + " (" + rol.getNombre() + ")");
        return u;
    }

    @Transactional
    public Usuario cambiarEstado(Integer id) {
        Usuario actual = sesion.usuarioActual();
        Usuario u = buscar(id);
        if (u.getId().equals(actual.getId())) {
            throw new ReglaNegocioException("No puede desactivar su propia cuenta.");
        }
        u.setActivo(!Boolean.TRUE.equals(u.getActivo()));
        usuarios.save(u);
        bitacora.registrar(actual.getId(), Boolean.TRUE.equals(u.getActivo()) ? "ACTIVAR" : "DESACTIVAR", "usuario",
                u.getId(), "Usuario " + u.getUsername());
        return u;
    }

    /** Contraseña obligatoria al crear; al editar solo se cambia si se escribe una nueva. */
    private void validarPassword(UsuarioForm f, boolean nuevo) {
        String p = f.getPassword();
        if (Textos.vacio(p)) {
            if (nuevo) throw new ReglaNegocioException("password", "La contraseña es obligatoria.");
            return;
        }
        if (p.length() < 8 || p.length() > 72)
            throw new ReglaNegocioException("password", "La contraseña debe tener entre 8 y 72 caracteres.");
        if (!p.matches(".*[A-Za-z].*") || !p.matches(".*\\d.*"))
            throw new ReglaNegocioException("password", "La contraseña debe tener al menos una letra y un número.");
        if (!p.equals(f.getConfirmarPassword()))
            throw new ReglaNegocioException("confirmarPassword", "Las contraseñas no coinciden.");
    }
}
