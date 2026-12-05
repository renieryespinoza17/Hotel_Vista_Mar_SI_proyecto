package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.Cotizacion;
import hn.unah.hotelvistamar.dto.ReservaForm;
import hn.unah.hotelvistamar.model.Cancelacion;
import hn.unah.hotelvistamar.model.Habitacion;
import hn.unah.hotelvistamar.model.Reservacion;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import hn.unah.hotelvistamar.service.ReservacionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Reservaciones de habitaciones (RF-05, RF-06, RF-07, RF-31, RF-32). Administrador y Recepcionista. */
@Controller
@RequestMapping("/reservaciones")
public class ReservacionController {

    private final ReservacionService servicio;

    public ReservacionController(ReservacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Integer estado,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("reservaciones", servicio.buscar(q, estado, desde, hasta, pagina));
        model.addAttribute("estados", servicio.estados());
        model.addAttribute("q", q);
        model.addAttribute("fEstado", estado);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "reservaciones/lista";
    }

    /**
     * Paso 1 de la pantalla: buscar disponibilidad (los parámetros llegan por GET).
     * Paso 2: elegir habitaciones y cliente, y guardar (POST /guardar).
     */
    @GetMapping("/nueva")
    public String nueva(@ModelAttribute("form") ReservaForm form, BindingResult br,
                        @RequestParam(required = false) Integer cliente, Model model) {
        if (cliente != null) form.setIdCliente(cliente);
        // br recibe errores de conversión (por ejemplo, una fecha mal escrita en la dirección) sin romper la página
        if (form.getFechaEntrada() == null || br.hasFieldErrors("fechaEntrada") || br.hasFieldErrors("fechaSalida")) {
            form.setFechaEntrada(LocalDate.now());
            form.setFechaSalida(LocalDate.now().plusDays(1));
        } else {
            buscarDisponibilidad(form, model);
        }
        cargarListas(model);
        return "reservaciones/nueva";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") ReservaForm form, BindingResult br,
                          Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Reservacion r = servicio.crear(form);
                ra.addFlashAttribute("exito", "Reservación " + r.getCodigo() + " registrada para "
                        + r.getCliente().getNombreCompleto() + ".");
                return "redirect:/reservaciones/" + r.getId();
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        buscarDisponibilidad(form, model);
        cargarListas(model);
        return "reservaciones/nueva";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        Reservacion r = servicio.buscarPorId(id);
        model.addAttribute("r", r);
        Cancelacion c = servicio.cancelacionDe(id).orElse(null);
        model.addAttribute("cancelacion", c);
        if (r.esCancelable()) {
            try {
                model.addAttribute("vistaCancelacion", servicio.vistaCancelacion(r));
            } catch (ReglaNegocioException e) {
                model.addAttribute("sinPolitica", e.getMessage());
            }
        }
        return "reservaciones/detalle";
    }

    @PostMapping("/{id}/confirmar")
    public String confirmar(@PathVariable Integer id, RedirectAttributes ra) {
        Reservacion r = servicio.confirmar(id);
        ra.addFlashAttribute("exito", "Reservación " + r.getCodigo() + " confirmada.");
        return "redirect:/reservaciones/" + id;
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Integer id, @RequestParam(required = false) String motivo, RedirectAttributes ra) {
        Cancelacion c = servicio.cancelar(id, motivo);
        ra.addFlashAttribute("exito", "Reservación cancelada. Política aplicada: " + c.getPolitica().getDescripcion()
                + ". Reembolso: L " + c.getMontoReembolso() + ".");
        return "redirect:/reservaciones/" + id;
    }

    /** Busca habitaciones libres y sus precios; si las fechas no son válidas deja el mensaje para la vista. */
    private void buscarDisponibilidad(ReservaForm form, Model model) {
        model.addAttribute("buscado", true);
        try {
            List<Habitacion> libres = servicio.disponibles(form.getFechaEntrada(), form.getFechaSalida(), form.getIdTipo());
            Map<Integer, Cotizacion> precios = servicio.cotizar(libres, form.getFechaEntrada(), form.getFechaSalida());
            model.addAttribute("disponibles", libres);
            model.addAttribute("precios", precios);
            model.addAttribute("noches", java.time.temporal.ChronoUnit.DAYS.between(form.getFechaEntrada(), form.getFechaSalida()));
        } catch (ReglaNegocioException e) {
            model.addAttribute("errorBusqueda", e.getMessage());
            model.addAttribute("disponibles", List.of());
        }
    }

    private void cargarListas(Model model) {
        model.addAttribute("tipos", servicio.tipos());
        model.addAttribute("clientes", servicio.clientes());
        model.addAttribute("canales", servicio.canales());
    }
}
