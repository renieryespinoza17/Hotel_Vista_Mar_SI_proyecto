package hn.unah.hotelvistamar.repository;

import hn.unah.hotelvistamar.model.TareaHabitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TareaHabitacionRepository extends JpaRepository<TareaHabitacion, Integer> {

    /** Orden de trabajo: primero las de prioridad Alta, luego Media y Baja; dentro de cada una, la más antigua. */
    String ORDEN = " ORDER BY CASE t.prioridad WHEN 'Alta' THEN 1 WHEN 'Media' THEN 2 ELSE 3 END, t.id";

    @Query("""
           SELECT t FROM TareaHabitacion t
            WHERE (:idEstado IS NULL OR t.estado.id = :idEstado)
              AND (:idTipo IS NULL OR t.tipo.id = :idTipo)
              AND (:prioridad IS NULL OR :prioridad = '' OR t.prioridad = :prioridad)
              AND (:numero IS NULL OR :numero = '' OR t.habitacion.numero = :numero)
           """ + ORDEN)
    List<TareaHabitacion> buscar(@Param("idEstado") Integer idEstado, @Param("idTipo") Integer idTipo,
                                 @Param("prioridad") String prioridad, @Param("numero") String numero);

    /** RF-25 · Tareas activas asignadas a un empleado de mantenimiento. */
    @Query("SELECT t FROM TareaHabitacion t WHERE t.asignado.id = :idUsuario AND t.estado.nombre IN ('Pendiente', 'En proceso')" + ORDEN)
    List<TareaHabitacion> activasDe(@Param("idUsuario") Integer idUsuario);

    /** Tareas pendientes sin responsable, que cualquier empleado de mantenimiento puede tomar. */
    @Query("SELECT t FROM TareaHabitacion t WHERE t.asignado IS NULL AND t.estado.nombre = 'Pendiente'" + ORDEN)
    List<TareaHabitacion> sinAsignar();

    @Query("SELECT t FROM TareaHabitacion t WHERE t.asignado.id = :idUsuario AND t.estado.nombre IN ('Terminada', 'Cancelada') ORDER BY t.id DESC")
    List<TareaHabitacion> historialDe(@Param("idUsuario") Integer idUsuario);

    @Query("SELECT t FROM TareaHabitacion t WHERE t.habitacion.id = :idHabitacion AND t.estado.nombre IN ('Pendiente', 'En proceso')")
    List<TareaHabitacion> activasDeHabitacion(@Param("idHabitacion") Integer idHabitacion);
}
