package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.EstadoHabitacion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EstadoHabitacionRepository extends JpaRepository<EstadoHabitacion, Integer> {

    Optional<EstadoHabitacion> findByNombre(String nombre);
}
