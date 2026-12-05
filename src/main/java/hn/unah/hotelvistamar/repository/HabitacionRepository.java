package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.Habitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HabitacionRepository extends JpaRepository<Habitacion, Integer> {

    Optional<Habitacion> findByNumero(String numero);

    long countByTipo_Id(Integer idTipo);

    /** Filtros opcionales del listado: si un parámetro es null no se aplica. */
    @Query("""
           SELECT h FROM Habitacion h
            WHERE (:idTipo IS NULL OR h.tipo.id = :idTipo)
              AND (:idEstado IS NULL OR h.estado.id = :idEstado)
              AND (:activo IS NULL OR h.activo = :activo)
            ORDER BY h.numero
           """)
    List<Habitacion> buscar(@Param("idTipo") Integer idTipo,
                            @Param("idEstado") Integer idEstado,
                            @Param("activo") Boolean activo);
}
