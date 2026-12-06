package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Reservacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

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

    /** Reservaciones en ciertos estados cuya entrada ya llegó (o es hoy) y cuya salida todavía no pasó. */
    @Query("""
           SELECT r FROM Reservacion r
            WHERE r.estado.nombre IN :estados AND r.fechaEntrada <= :hoy AND r.fechaSalida > :hoy
            ORDER BY r.fechaEntrada, r.id
           """)
    List<Reservacion> vigentesHoy(@Param("estados") List<String> estados, @Param("hoy") LocalDate hoy);

    @Query("SELECT r FROM Reservacion r WHERE r.estado.nombre = :estado ORDER BY r.fechaSalida, r.id")
    List<Reservacion> porEstado(@Param("estado") String estado);

    /** Reservaciones que nunca hicieron check-in y cuya salida ya pasó o es hoy: candidatas a "No se presentó". */
    @Query("""
           SELECT r FROM Reservacion r
            WHERE r.estado.nombre IN ('Pendiente', 'Confirmada') AND r.fechaSalida <= :hoy
            ORDER BY r.fechaEntrada
           """)
    List<Reservacion> sinLlegar(@Param("hoy") LocalDate hoy);
}
