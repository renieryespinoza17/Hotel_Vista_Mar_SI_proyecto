package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Factura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface FacturaRepository extends JpaRepository<Factura, Integer> {

    @Query("""
           SELECT f FROM Factura f
            WHERE (:q IS NULL OR :q = ''
                   OR f.numero LIKE CONCAT('%', :q, '%')
                   OR LOWER(CONCAT(f.cliente.nombre, ' ', f.cliente.apellido)) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:estado IS NULL OR :estado = '' OR f.estado = :estado)
              AND (:desde IS NULL OR f.fechaEmision >= :desde)
              AND (:hasta IS NULL OR f.fechaEmision < :hasta)
           """)
    Page<Factura> buscar(@Param("q") String q, @Param("estado") String estado,
                         @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta, Pageable pageable);

    @Query("SELECT f FROM Factura f WHERE f.reservacion.id = :idReservacion ORDER BY f.id")
    List<Factura> deReservacion(@Param("idReservacion") Integer idReservacion);

    @Query("SELECT f FROM Factura f WHERE f.reservacionSalon.id = :idEvento ORDER BY f.id")
    List<Factura> deEvento(@Param("idEvento") Integer idEvento);
}
