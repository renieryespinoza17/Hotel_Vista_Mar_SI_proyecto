package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.ConsumoServicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConsumoServicioRepository extends JpaRepository<ConsumoServicio, Integer> {

    @Query("SELECT c FROM ConsumoServicio c WHERE c.reservacionHabitacion.reservacion.id = :idReservacion ORDER BY c.id")
    List<ConsumoServicio> deReservacion(@Param("idReservacion") Integer idReservacion);
}
