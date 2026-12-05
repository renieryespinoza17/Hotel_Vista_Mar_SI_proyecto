package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ServicioRepository extends JpaRepository<Servicio, Integer> {

    Optional<Servicio> findByNombreIgnoreCase(String nombre);

    @Query("SELECT s FROM Servicio s ORDER BY s.categoria.aplicaA DESC, s.categoria.nombre, s.nombre")
    List<Servicio> listarOrdenados();
}
