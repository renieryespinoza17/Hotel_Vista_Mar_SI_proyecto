package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.HabitacionForm;
import hn.unah.hotelvistamar.model.EstadoHabitacion;
import hn.unah.hotelvistamar.model.Habitacion;
import hn.unah.hotelvistamar.service.HabitacionService;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** RF-03 · Habitaciones. Consultar: Administrador y Recepcionista. Crear y modificar: Administrador. */
@Controller
@RequestMapping("/habitaciones")
public class HabitacionController {

    private final HabitacionService servicio;

    public HabitacionController(HabitacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Integer tipo,
                         @RequestParam(required = false) Integer estado,
                         @RequestParam(required = false) Boolean activo, Model model) {
        model.addAttribute("habitaciones", servicio.buscar(tipo, estado, activo));
        model.addAttribute("tipos", servicio.tipos());
        model.addAttribute("estados", servicio.estados());
        model.addAttribute("fTipo", tipo);
        model.addAttribute("fEstado", estado);
        model.addAttribute("fActivo", activo);
        return "habitaciones/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        HabitacionForm form = new HabitacionForm();
        form.setPiso(1);
        servicio.estados().stream().filter(e -> EstadoHabitacion.DISPONIBLE.equals(e.getNombre()))
                .findFirst().ifPresent(e -> form.setIdEstado(e.getId()));
        model.addAttribute("form", form);
        cargarListas(model, null);
        return "habitaciones/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Habitacion h = servicio.buscarPorId(id);
        model.addAttribute("form", servicio.aFormulario(h));
        cargarListas(model, h.getEstado().getNombre());
        return "habitaciones/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") HabitacionForm form, BindingResult br,
                          Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Habitacion h = servicio.guardar(form);
                ra.addFlashAttribute("exito", "Habitación " + h.getNumero() + " guardada correctamente.");
                return "redirect:/habitaciones";
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        String estadoActual = form.getId() == null ? null : servicio.buscarPorId(form.getId()).getEstado().getNombre();
        cargarListas(model, estadoActual);
        return "habitaciones/form";
    }

    @PostMapping("/{id}/activo")
    public String cambiarActivo(@PathVariable Integer id, RedirectAttributes ra) {
        Habitacion h = servicio.cambiarActivo(id);
        ra.addFlashAttribute("exito", "La habitación " + h.getNumero()
                + (Boolean.TRUE.equals(h.getActivo()) ? " volvió a la venta." : " se retiró de la venta."));
        return "redirect:/habitaciones";
    }

    /** "Ocupada" solo aparece si la habitación ya lo está: ese estado lo ponen el check-in y el check-out. */
    private void cargarListas(Model model, String estadoActual) {
        model.addAttribute("tipos", servicio.tipos());
        List<EstadoHabitacion> estados = servicio.estados().stream()
                .filter(e -> !EstadoHabitacion.OCUPADA.equals(e.getNombre()) || EstadoHabitacion.OCUPADA.equals(estadoActual))
                .toList();
        model.addAttribute("estados", estados);
    }
}
