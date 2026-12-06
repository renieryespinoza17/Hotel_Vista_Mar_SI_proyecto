package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.*;
import hn.unah.hotelvistamar.service.CatalogoService;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.function.Supplier;

/**
 * Catálogos del administrador (RF-22, RF-30, RF-32). Cada página muestra la lista a la izquierda
 * y el formulario (nuevo o edición con ?editar=id) a la derecha.
 */
@Controller
@RequestMapping("/catalogos")
public class CatalogoController {

    private final CatalogoService servicio;

    public CatalogoController(CatalogoService servicio) {
        this.servicio = servicio;
    }

    /** Guarda y redirige; si hay errores vuelve a mostrar la misma página con los mensajes. */
    private String procesar(BindingResult br, RedirectAttributes ra, Supplier<String> guardar,
                            String redireccion, Runnable cargarLista, String vista) {
        if (!br.hasErrors()) {
            try {
                ra.addFlashAttribute("exito", guardar.get());
                return "redirect:" + redireccion;
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        cargarLista.run();
        return vista;
    }

    // ------------------------------------------------------------------ servicios
    @GetMapping("/servicios")
    public String servicios(@RequestParam(required = false) Integer editar, Model model) {
        model.addAttribute("form", servicio.formServicio(editar));
        cargarServicios(model);
        return "catalogos/servicios";
    }

    @PostMapping("/servicios/guardar")
    public String guardarServicio(@Valid @ModelAttribute("form") ServicioForm form, BindingResult br,
                                  Model model, RedirectAttributes ra) {
        return procesar(br, ra, () -> "Servicio " + servicio.guardarServicio(form).getNombre() + " guardado.",
                "/catalogos/servicios", () -> cargarServicios(model), "catalogos/servicios");
    }

    @PostMapping("/servicios/{id}/activo")
    public String activoServicio(@PathVariable Integer id, RedirectAttributes ra) {
        var s = servicio.cambiarActivoServicio(id);
        ra.addFlashAttribute("exito", s.getNombre() + (Boolean.TRUE.equals(s.getActivo()) ? " está disponible." : " ya no se ofrece."));
        return "redirect:/catalogos/servicios";
    }

    private void cargarServicios(Model model) {
        model.addAttribute("servicios", servicio.servicios());
        model.addAttribute("categorias", servicio.categorias());
    }

    // ------------------------------------------------------------------ salones
    @GetMapping("/salones")
    public String salones(@RequestParam(required = false) Integer editar, Model model) {
        model.addAttribute("form", servicio.formSalon(editar));
        model.addAttribute("salones", servicio.salones());
        return "catalogos/salones";
    }

    @PostMapping("/salones/guardar")
    public String guardarSalon(@Valid @ModelAttribute("form") SalonForm form, BindingResult br,
                               Model model, RedirectAttributes ra) {
        return procesar(br, ra, () -> "Salón " + servicio.guardarSalon(form).getNombre() + " guardado.",
                "/catalogos/salones", () -> model.addAttribute("salones", servicio.salones()), "catalogos/salones");
    }

    @PostMapping("/salones/{id}/activo")
    public String activoSalon(@PathVariable Integer id, RedirectAttributes ra) {
        var s = servicio.cambiarActivoSalon(id);
        ra.addFlashAttribute("exito", s.getNombre() + (Boolean.TRUE.equals(s.getActivo()) ? " volvió a la venta." : " se retiró de la venta."));
        return "redirect:/catalogos/salones";
    }

    // ------------------------------------------------------------------ temporadas
    @GetMapping("/temporadas")
    public String temporadas(@RequestParam(required = false) Integer editar, Model model) {
        model.addAttribute("form", servicio.formTemporada(editar));
        model.addAttribute("temporadas", servicio.temporadas());
        return "catalogos/temporadas";
    }

    @PostMapping("/temporadas/guardar")
    public String guardarTemporada(@Valid @ModelAttribute("form") TemporadaForm form, BindingResult br,
                                   Model model, RedirectAttributes ra) {
        return procesar(br, ra, () -> "Temporada " + servicio.guardarTemporada(form).getNombre() + " guardada.",
                "/catalogos/temporadas", () -> model.addAttribute("temporadas", servicio.temporadas()), "catalogos/temporadas");
    }

    @PostMapping("/temporadas/{id}/eliminar")
    public String eliminarTemporada(@PathVariable Integer id, RedirectAttributes ra) {
        servicio.eliminarTemporada(id);
        ra.addFlashAttribute("exito", "Temporada eliminada.");
        return "redirect:/catalogos/temporadas";
    }

    // ------------------------------------------------------------------ políticas de cancelación
    @GetMapping("/politicas")
    public String politicas(@RequestParam(required = false) Integer editar, Model model) {
        model.addAttribute("form", servicio.formPolitica(editar));
        model.addAttribute("politicas", servicio.politicas());
        return "catalogos/politicas";
    }

    @PostMapping("/politicas/guardar")
    public String guardarPolitica(@Valid @ModelAttribute("form") PoliticaForm form, BindingResult br,
                                  Model model, RedirectAttributes ra) {
        return procesar(br, ra, () -> { servicio.guardarPolitica(form); return "Política de cancelación guardada."; },
                "/catalogos/politicas", () -> model.addAttribute("politicas", servicio.politicas()), "catalogos/politicas");
    }

    @PostMapping("/politicas/{id}/activo")
    public String activoPolitica(@PathVariable Integer id, RedirectAttributes ra) {
        var p = servicio.cambiarActivoPolitica(id);
        ra.addFlashAttribute("exito", "La regla quedó " + (Boolean.TRUE.equals(p.getActivo()) ? "activa." : "inactiva."));
        return "redirect:/catalogos/politicas";
    }

    // ------------------------------------------------------------------ CAI
    @GetMapping("/cai")
    public String cai(@RequestParam(required = false) Integer editar, Model model) {
        model.addAttribute("form", servicio.formCai(editar));
        datosCai(model);
        return "catalogos/cai";
    }

    @PostMapping("/cai/guardar")
    public String guardarCai(@Valid @ModelAttribute("form") CaiForm form, BindingResult br,
                             Model model, RedirectAttributes ra) {
        return procesar(br, ra, () -> "CAI " + servicio.guardarCai(form).getNumeroCai() + " guardado.",
                "/catalogos/cai", () -> datosCai(model), "catalogos/cai");
    }

    private void datosCai(Model model) {
        model.addAttribute("cais", servicio.cais());
        model.addAttribute("hoy", java.time.LocalDate.now());
        model.addAttribute("manana", java.time.LocalDate.now().plusDays(1));
    }

    @PostMapping("/cai/{id}/desactivar")
    public String desactivarCai(@PathVariable Integer id, RedirectAttributes ra) {
        var c = servicio.desactivarCai(id);
        ra.addFlashAttribute("exito", "El CAI " + c.getNumeroCai() + " quedó inactivo.");
        return "redirect:/catalogos/cai";
    }

    @PostMapping("/cai/{id}/activar")
    public String activarCai(@PathVariable Integer id, @RequestParam(required = false) String justificacion, RedirectAttributes ra) {
        var c = servicio.activarCai(id, justificacion);
        ra.addFlashAttribute("exito", "El CAI " + c.getNumeroCai() + " quedó en uso para el punto de emisión " + c.getPuntoEmision()
                + ". Si había otro activo en ese punto, se desactivó.");
        return "redirect:/catalogos/cai";
    }
}
