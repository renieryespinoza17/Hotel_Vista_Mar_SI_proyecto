package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    java.util.List<Usuario> findAllByOrderByNombreCompletoAsc();

    /** Usuarios activos de un rol (por ejemplo, el personal de mantenimiento para asignar tareas). */
    @org.springframework.data.jpa.repository.Query(
            "SELECT u FROM Usuario u WHERE u.rol.nombre = :rol AND u.activo = TRUE ORDER BY u.nombreCompleto")
    java.util.List<Usuario> activosDelRol(@org.springframework.data.repository.query.Param("rol") String rol);
}
