package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Integer> {

    Optional<Cliente> findByTipoDocumento_IdAndNumeroDocumento(Integer idTipoDoc, String numeroDocumento);

    /** Búsqueda por nombre, apellido, documento o teléfono. */
    @Query("""
           SELECT c FROM Cliente c
            WHERE :q IS NULL OR :q = ''
               OR LOWER(CONCAT(c.nombre, ' ', c.apellido)) LIKE LOWER(CONCAT('%', :q, '%'))
               OR c.numeroDocumento LIKE CONCAT('%', :q, '%')
               OR c.telefono LIKE CONCAT('%', :q, '%')
           """)
    Page<Cliente> buscar(@Param("q") String q, Pageable pageable);
}
