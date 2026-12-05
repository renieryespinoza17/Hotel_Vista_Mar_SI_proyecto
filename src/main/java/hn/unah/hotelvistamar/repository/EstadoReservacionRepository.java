package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.EstadoReservacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EstadoReservacionRepository extends JpaRepository<EstadoReservacion, Integer> {

    java.util.Optional<EstadoReservacion> findByNombre(String nombre);

}
