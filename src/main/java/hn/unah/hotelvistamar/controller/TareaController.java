package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.TareaForm;
import hn.unah.hotelvistamar.model.TareaHabitacion;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import hn.unah.hotelvistamar.service.TareaService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/** Limpieza y mantenimiento de habitaciones (RF-23, RF-24, RF-25). */
@Controller
@RequestMapping("/tareas")
public class TareaController {

    private final TareaService tareas;

    public TareaController(TareaService tareas) {
        this.tareas = tareas;
    }

    /** Mantenimiento ve solo sus tareas y las libres; recepción y administración ven todas con filtros. */
    @GetMapping
    public String listar(@RequestParam(required = false) Integer estado,
                         @RequestParam(required = false) Integer tipo,
                         @RequestParam(required = false) String prioridad,
                         @RequestParam(required = false) String habitacion, Model model) {
        if (tareas.esMantenimiento()) {
            java.util.List<TareaHabitacion> mias = tareas.misTareas();
            java.util.List<TareaHabitacion> historial = tareas.miHistorial();
            java.time.LocalDate hoy = java.time.LocalDate.now();
            model.addAttribute("mias", mias);
            model.addAttribute("libres", tareas.sinAsignar());
            model.addAttribute("historial", historial);
            // indicadores del mockup 7
            model.addAttribute("kpiPendientes", mias.stream().filter(t -> "Pendiente".equals(t.getEstado().getNombre())).count());
            model.addAttribute("kpiEnProceso", mias.stream().filter(t -> "En proceso".equals(t.getEstado().getNombre())).count());
            model.addAttribute("kpiTerminadasHoy", historial.stream().filter(t -> "Terminada".equals(t.getEstado().getNombre())
                    && t.getFechaFin() != null && t.getFechaFin().toLocalDate().equals(hoy)).count());
            model.addAttribute("kpiFueraServicio", tareas.habitacionesActivas().stream()
                    .filter(h -> "Mantenimiento".equals(h.getEstado().getNombre())).count());
            return "tareas/mis-tareas";
        }
        // sin filtros se muestran las tareas que faltan por hacer (Pendiente y En proceso)
        boolean soloActivas = estado == null && tipo == null && prioridad == null && habitacion == null;
        java.util.List<TareaHabitacion> lista = tareas.buscar(estado, tipo, prioridad, habitacion);
        if (soloActivas) lista = lista.stream().filter(TareaHabitacion::isActiva).toList();
        model.addAttribute("tareas", lista);
        model.addAttribute("soloActivas", soloActivas);
        model.addAttribute("estados", tareas.estados());
        model.addAttribute("tipos", tareas.tipos());
        model.addAttribute("personal", tareas.personalMantenimiento());
        model.addAttribute("fEstado", estado);
        model.addAttribute("fTipo", tipo);
        model.addAttribute("fPrioridad", prioridad);
        model.addAttribute("fHabitacion", habitacion);
        return "tareas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(@RequestParam(required = false) Integer habitacion, Model model) {
        TareaForm f = new TareaForm();
        f.setIdHabitacion(habitacion);
        model.addAttribute("form", f);
        cargar(model);
        return "tareas/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") TareaForm f, BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                TareaHabitacion t = tareas.crear(f);
                ra.addFlashAttribute("exito", "Tarea registrada para la habitación " + t.getHabitacion().getNumero()
                        + ". Estado actual de la habitación: " + t.getHabitacion().getEstado().getNombre() + ".");
                return "redirect:/tareas";
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        cargar(model);
        return "tareas/form";
    }

    @PostMapping("/{id}/tomar")
    public String tomar(@PathVariable Integer id, RedirectAttributes ra) {
        TareaHabitacion t = tareas.tomar(id);
        ra.addFlashAttribute("exito", "Tomó la tarea de la habitación " + t.getHabitacion().getNumero() + ".");
        return "redirect:/tareas";
    }

    @PostMapping("/{id}/iniciar")
    public String iniciar(@PathVariable Integer id, RedirectAttributes ra) {
        TareaHabitacion t = tareas.iniciar(id);
        ra.addFlashAttribute("exito", "Tarea de la habitación " + t.getHabitacion().getNumero() + " en proceso.");
        return "redirect:/tareas";
    }

    @PostMapping("/{id}/terminar")
    public String terminar(@PathVariable Integer id, @RequestParam(required = false) BigDecimal costo, RedirectAttributes ra) {
        TareaHabitacion t = tareas.terminar(id, costo);
        ra.addFlashAttribute("exito", "Tarea terminada. La habitación " + t.getHabitacion().getNumero() + " quedó "
                + t.getHabitacion().getEstado().getNombre() + ".");
        return "redirect:/tareas";
    }

    @PostMapping("/{id}/asignar")
    public String asignar(@PathVariable Integer id, @RequestParam(required = false) Integer idUsuario, RedirectAttributes ra) {
        TareaHabitacion t = tareas.asignar(id, idUsuario);
        ra.addFlashAttribute("exito", "Tarea asignada a " + t.getAsignado().getNombreCompleto() + ".");
        return "redirect:/tareas";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Integer id, @RequestParam(required = false) String motivo, RedirectAttributes ra) {
        TareaHabitacion t = tareas.cancelar(id, motivo);
        ra.addFlashAttribute("exito", "Tarea cancelada. La habitación " + t.getHabitacion().getNumero() + " quedó "
                + t.getHabitacion().getEstado().getNombre() + ".");
        return "redirect:/tareas";
    }

    private void cargar(Model model) {
        model.addAttribute("habitaciones", tareas.habitacionesActivas());
        model.addAttribute("tipos", tareas.tipos());
        model.addAttribute("personal", tareas.personalMantenimiento());
        model.addAttribute("esMantenimiento", tareas.esMantenimiento());
    }
}
