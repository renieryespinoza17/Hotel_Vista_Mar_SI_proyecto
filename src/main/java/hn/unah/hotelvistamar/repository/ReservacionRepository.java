package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Reservacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;

public interface ReservacionRepository extends JpaRepository<Reservacion, Integer> {

    /** Listado con filtros opcionales: texto (código o cliente), estado y rango de fecha de entrada. */
    @Query("""
           SELECT r FROM Reservacion r
            WHERE (:q IS NULL OR :q = ''
                   OR LOWER(r.codigo) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR LOWER(CONCAT(r.cliente.nombre, ' ', r.cliente.apellido)) LIKE LOWER(CONCAT('%', :q, '%'))
                   OR r.cliente.numeroDocumento LIKE CONCAT('%', :q, '%'))
              AND (:idEstado IS NULL OR r.estado.id = :idEstado)
              AND (:desde IS NULL OR r.fechaEntrada >= :desde)
              AND (:hasta IS NULL OR r.fechaEntrada <= :hasta)
           """)
    Page<Reservacion> buscar(@Param("q") String q, @Param("idEstado") Integer idEstado,
                             @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta, Pageable pageable);
}
