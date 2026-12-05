package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.PoliticaCancelacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PoliticaCancelacionRepository extends JpaRepository<PoliticaCancelacion, Integer> {

    @Query("SELECT p FROM PoliticaCancelacion p ORDER BY p.aplicaA, p.diasMinAnticipacion DESC")
    List<PoliticaCancelacion> listarOrdenadas();

    @Query("SELECT p FROM PoliticaCancelacion p WHERE p.aplicaA = :aplicaA AND p.diasMinAnticipacion = :dias")
    List<PoliticaCancelacion> buscarRegla(@Param("aplicaA") String aplicaA, @Param("dias") Integer dias);

    /** Políticas activas de mayor a menor anticipación: la primera que se cumpla es la que se aplica. */
    @Query("SELECT p FROM PoliticaCancelacion p WHERE p.aplicaA = :aplicaA AND p.activo = TRUE ORDER BY p.diasMinAnticipacion DESC")
    List<PoliticaCancelacion> activasDe(@Param("aplicaA") String aplicaA);
}
