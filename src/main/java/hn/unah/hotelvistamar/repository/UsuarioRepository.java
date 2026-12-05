package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    java.util.List<Usuario> findAllByOrderByNombreCompletoAsc();
}
