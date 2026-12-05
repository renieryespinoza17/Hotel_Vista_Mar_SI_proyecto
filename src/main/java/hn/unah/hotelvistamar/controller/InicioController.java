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

    public InicioController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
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
        return "inicio";
    }

    private int contar(String sql) {
        Integer n = jdbc.queryForObject(sql, Integer.class);
        return n == null ? 0 : n;
    }
}
