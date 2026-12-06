package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Cancelacion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CancelacionRepository extends JpaRepository<Cancelacion, Integer> {

    java.util.Optional<Cancelacion> findByReservacion_Id(Integer idReservacion);


    java.util.Optional<hn.unah.hotelvistamar.model.Cancelacion> findByReservacionSalon_Id(Integer idResSalon);
}
