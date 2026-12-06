package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.ReservacionSalon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface ReservacionSalonRepository extends JpaRepository<ReservacionSalon, Integer> {

    @Query("""
           SELECT r FROM ReservacionSalon r
            WHERE (:q IS NULL OR :q = ''
                   OR r.codigo LIKE CONCAT('%', :q, '%')
                   OR LOWER(CONCAT(r.cliente.nombre, ' ', r.cliente.apellido)) LIKE LOWER(CONCAT('%', :q, '%')))
              AND (:idSalon IS NULL OR r.salon.id = :idSalon)
              AND (:idEstado IS NULL OR r.estado.id = :idEstado)
              AND (:desde IS NULL OR r.fechaEvento >= :desde)
              AND (:hasta IS NULL OR r.fechaEvento <= :hasta)
           """)
    Page<ReservacionSalon> buscar(@Param("q") String q, @Param("idSalon") Integer idSalon, @Param("idEstado") Integer idEstado,
                                  @Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta, Pageable pageable);

    /** Eventos vigentes (no cancelados) entre dos fechas, para el calendario (RF-12). */
    @Query("""
           SELECT r FROM ReservacionSalon r
            WHERE r.fechaEvento BETWEEN :desde AND :hasta
              AND r.estado.nombre NOT IN ('Cancelada', 'No se presentó')
              AND (:idSalon IS NULL OR r.salon.id = :idSalon)
            ORDER BY r.fechaEvento, r.horaInicio
           """)
    List<ReservacionSalon> vigentesEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta,
                                         @Param("idSalon") Integer idSalon);

    /** Eventos del salón que se cruzan con el horario indicado (la base de datos también lo valida con un trigger). */
    @Query("""
           SELECT r FROM ReservacionSalon r
            WHERE r.salon.id = :idSalon AND r.fechaEvento = :fecha
              AND r.estado.nombre NOT IN ('Cancelada', 'No se presentó')
              AND r.horaInicio < :fin AND r.horaFin > :inicio
           """)
    List<ReservacionSalon> traslapes(@Param("idSalon") Integer idSalon, @Param("fecha") LocalDate fecha,
                                     @Param("inicio") LocalTime inicio, @Param("fin") LocalTime fin);
}
