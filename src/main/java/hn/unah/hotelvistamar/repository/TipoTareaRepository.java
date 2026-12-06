package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.TipoTarea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TipoTareaRepository extends JpaRepository<TipoTarea, Integer> {

    Optional<TipoTarea> findByNombre(String nombre);
}
