package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.TipoHabitacionForm;
import hn.unah.hotelvistamar.model.TipoHabitacion;
import hn.unah.hotelvistamar.service.HabitacionService;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

/** RF-03 · Tipos de habitación con su capacidad, precio base y recargo. Solo Administrador. */
@Controller
@RequestMapping("/tipos-habitacion")
public class TipoHabitacionController {

    private final HabitacionService servicio;

    public TipoHabitacionController(HabitacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(Model model) {
        Map<Integer, Long> cantidad = new LinkedHashMap<>();
        servicio.tipos().forEach(t -> cantidad.put(t.getId(), servicio.habitacionesDelTipo(t.getId())));
        model.addAttribute("tipos", servicio.tipos());
        model.addAttribute("cantidad", cantidad);
        return "tipos/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new TipoHabitacionForm());
        return "tipos/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        model.addAttribute("form", servicio.aFormulario(servicio.buscarTipo(id)));
        return "tipos/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") TipoHabitacionForm form, BindingResult br,
                          RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                TipoHabitacion t = servicio.guardarTipo(form);
                ra.addFlashAttribute("exito", "Tipo " + t.getNombre() + " guardado correctamente.");
                return "redirect:/tipos-habitacion";
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        return "tipos/form";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes ra) {
        servicio.eliminarTipo(id);
        ra.addFlashAttribute("exito", "Tipo de habitación eliminado.");
        return "redirect:/tipos-habitacion";
    }
}
