package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.EstadoTarea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EstadoTareaRepository extends JpaRepository<EstadoTarea, Integer> {

    Optional<EstadoTarea> findByNombre(String nombre);
}
