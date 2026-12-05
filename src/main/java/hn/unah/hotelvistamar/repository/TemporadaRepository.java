package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Temporada;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TemporadaRepository extends JpaRepository<Temporada, Integer> {

    java.util.List<Temporada> findAllByOrderByFechaInicioDesc();

    /** Temporadas que se cruzan con un rango de fechas. */
    java.util.List<Temporada> findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(java.time.LocalDate hasta, java.time.LocalDate desde);

}
