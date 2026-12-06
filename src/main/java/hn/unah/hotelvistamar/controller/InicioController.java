package hn.unah.hotelvistamar.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Panel de inicio con los indicadores del día. */
@Controller
public class InicioController {

    private final JdbcTemplate jdbc;

    private final hn.unah.hotelvistamar.service.SesionService sesion;
    private final hn.unah.hotelvistamar.repository.TipoHabitacionRepository tipos;
    private final hn.unah.hotelvistamar.repository.SalonRepository salones;

    public InicioController(JdbcTemplate jdbc, hn.unah.hotelvistamar.service.SesionService sesion,
                            hn.unah.hotelvistamar.repository.TipoHabitacionRepository tipos,
                            hn.unah.hotelvistamar.repository.SalonRepository salones) {
        this.jdbc = jdbc;
        this.sesion = sesion;
        this.tipos = tipos;
        this.salones = salones;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        Map<String, Integer> estados = new LinkedHashMap<>();
        jdbc.query("""
                SELECT e.nombre, COUNT(h.id_habitacion) AS total
                  FROM estado_habitacion e
                  LEFT JOIN habitacion h ON h.id_estado_hab = e.id_estado_hab AND h.activo = TRUE
                 GROUP BY e.id_estado_hab, e.nombre
                 ORDER BY e.id_estado_hab""",
                (RowCallbackHandler) rs -> estados.put(rs.getString("nombre"), rs.getInt("total")));

        String fecha = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-HN")));
        model.addAttribute("fechaHoy", fecha.substring(0, 1).toUpperCase() + fecha.substring(1));
        model.addAttribute("estados", estados);
        model.addAttribute("totalHabitaciones", estados.values().stream().mapToInt(Integer::intValue).sum());
        model.addAttribute("llegadasHoy", contar("""
                SELECT COUNT(*) FROM reservacion r JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
                 WHERE r.fecha_entrada = CURDATE() AND e.nombre IN ('Pendiente', 'Confirmada')"""));
        model.addAttribute("salidasHoy", contar("""
                SELECT COUNT(*) FROM reservacion r JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
                 WHERE r.fecha_salida = CURDATE() AND e.nombre = 'En curso'"""));
        model.addAttribute("eventosSemana", contar("""
                SELECT COUNT(*) FROM reservacion_salon rs JOIN estado_reservacion e ON e.id_estado_res = rs.id_estado_res
                 WHERE rs.fecha_evento BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 7 DAY)
                   AND e.nombre IN ('Pendiente', 'Confirmada')"""));
        model.addAttribute("tareasPendientes", contar("""
                SELECT COUNT(*) FROM tarea_habitacion t JOIN estado_tarea e ON e.id_estado_tarea = t.id_estado_tarea
                 WHERE e.nombre IN ('Pendiente', 'En proceso')"""));
        // Paso 7 · panel como el mockup 2: habitaciones reservadas para hoy y ocupación del día
        int total = estados.values().stream().mapToInt(Integer::intValue).sum();
        int ocupadas = estados.getOrDefault("Ocupada", 0);
        model.addAttribute("reservadasHoy", contar("""
                SELECT COUNT(*) FROM reservacion_habitacion rh
                  JOIN reservacion r ON r.id_reservacion = rh.id_reservacion
                  JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
                 WHERE r.fecha_entrada = CURDATE() AND e.nombre IN ('Pendiente', 'Confirmada')"""));
        model.addAttribute("porLimpiar", estados.getOrDefault("Sucia", 0) + estados.getOrDefault("En limpieza", 0));
        model.addAttribute("ocupacionHoy", total == 0 ? 0 : Math.round(100.0 * ocupadas / total));
        Integer mias = jdbc.queryForObject("""
                SELECT COUNT(*) FROM tarea_habitacion t JOIN estado_tarea e ON e.id_estado_tarea = t.id_estado_tarea
                 WHERE t.id_usuario_asignado = ? AND e.nombre IN ('Pendiente', 'En proceso')""",
                Integer.class, sesion.idUsuarioActual());
        model.addAttribute("misTareas", mias == null ? 0 : mias);
        model.addAttribute("tareasLibres", contar("""
                SELECT COUNT(*) FROM tarea_habitacion t JOIN estado_tarea e ON e.id_estado_tarea = t.id_estado_tarea
                 WHERE t.id_usuario_asignado IS NULL AND e.nombre = 'Pendiente'"""));
        // Galería: tipos de habitación con su foto y cuántas están disponibles ahora, y los salones activos
        Map<Integer, Integer> libresPorTipo = new java.util.HashMap<>();
        jdbc.query("""
                SELECT h.id_tipo, COUNT(*) AS libres FROM habitacion h
                  JOIN estado_habitacion e ON e.id_estado_hab = h.id_estado_hab
                 WHERE h.activo = TRUE AND e.nombre = 'Disponible' GROUP BY h.id_tipo""",
                (RowCallbackHandler) rs -> libresPorTipo.put(rs.getInt("id_tipo"), rs.getInt("libres")));
        model.addAttribute("tiposHabitacion", tipos.findAll(org.springframework.data.domain.Sort.by("precioBase")));
        model.addAttribute("libresPorTipo", libresPorTipo);
        model.addAttribute("salonesActivos", salones.findAll(org.springframework.data.domain.Sort.by("nombre")).stream()
                .filter(x -> Boolean.TRUE.equals(x.getActivo())).toList());
        return "inicio";
    }

    private int contar(String sql) {
        Integer n = jdbc.queryForObject(sql, Integer.class);
        return n == null ? 0 : n;
    }
}
