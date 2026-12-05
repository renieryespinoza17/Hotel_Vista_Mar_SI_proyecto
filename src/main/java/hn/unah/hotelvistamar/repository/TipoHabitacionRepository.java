package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.TipoHabitacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TipoHabitacionRepository extends JpaRepository<TipoHabitacion, Integer> {

    Optional<TipoHabitacion> findByNombreIgnoreCase(String nombre);
}
