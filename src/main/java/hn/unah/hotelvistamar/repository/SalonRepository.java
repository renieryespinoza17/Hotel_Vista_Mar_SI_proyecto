package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Salon;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalonRepository extends JpaRepository<Salon, Integer> {

    java.util.Optional<Salon> findByNombreIgnoreCase(String nombre);

}
