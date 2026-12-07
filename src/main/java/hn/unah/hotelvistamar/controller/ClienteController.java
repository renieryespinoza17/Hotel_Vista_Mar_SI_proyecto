package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.ClienteForm;
import hn.unah.hotelvistamar.model.Cliente;
import hn.unah.hotelvistamar.service.ClienteService;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;

/** RF-04 · Registro de clientes. Administrador y Recepcionista. */
@Controller
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService servicio;

    public ClienteController(ClienteService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("clientes", servicio.buscar(q, pagina));
        model.addAttribute("q", q);
        return "clientes/lista";
    }

    /**
     * Nuevo cliente. Si se viene desde "Nueva reservación" (volver=reserva) se guardan las fechas y el tipo
     * buscados para regresar a la misma disponibilidad con el cliente ya elegido.
     */
    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) String volver,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEntrada,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaSalida,
                        @RequestParam(required = false) Integer idTipo, Model model) {
        ClienteForm form = new ClienteForm();
        form.setIdTipoDoc(1);   // DNI
        form.setIdPais(1);      // Honduras
        model.addAttribute("form", form);
        datosRegreso(model, volver, fechaEntrada, fechaSalida, idTipo);
        cargarListas(model);
        return "clientes/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        model.addAttribute("form", servicio.aFormulario(servicio.buscarPorId(id)));
        cargarListas(model);
        return "clientes/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") ClienteForm form, BindingResult br,
                          @RequestParam(required = false) String volver,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEntrada,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaSalida,
                          @RequestParam(required = false) Integer idTipo,
                          Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Cliente c = servicio.guardar(form);
                ra.addFlashAttribute("exito", "Cliente " + c.getNombreCompleto() + " guardado correctamente.");
                if ("reserva".equals(volver)) {
                    ra.addFlashAttribute("exito", "Cliente " + c.getNombreCompleto()
                            + " registrado. Ya quedó elegido: termine la reservación.");
                    return "redirect:" + urlReserva(fechaEntrada, fechaSalida, idTipo, c.getId());
                }
                return "redirect:/clientes";
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        datosRegreso(model, volver, fechaEntrada, fechaSalida, idTipo);
        cargarListas(model);
        return "clientes/form";
    }

    /** Deja en la vista los datos de la búsqueda de la reservación para no perderlos. */
    private void datosRegreso(Model model, String volver, LocalDate entrada, LocalDate salida, Integer idTipo) {
        if (!"reserva".equals(volver)) return;
        model.addAttribute("volver", "reserva");
        model.addAttribute("rEntrada", entrada);
        model.addAttribute("rSalida", salida);
        model.addAttribute("rTipo", idTipo);
        model.addAttribute("urlRegreso", urlReserva(entrada, salida, idTipo, null));
    }

    /** /reservaciones/nueva con las mismas fechas y tipo (y el cliente, si ya existe). */
    static String urlReserva(LocalDate entrada, LocalDate salida, Integer idTipo, Integer idCliente) {
        UriComponentsBuilder u = UriComponentsBuilder.fromPath("/reservaciones/nueva");
        if (entrada != null && salida != null) {
            u.queryParam("fechaEntrada", entrada).queryParam("fechaSalida", salida);
            if (idTipo != null) u.queryParam("idTipo", idTipo);
        }
        if (idCliente != null) u.queryParam("cliente", idCliente);
        return u.build().toUriString();
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes ra) {
        servicio.eliminar(id);
        ra.addFlashAttribute("exito", "Cliente eliminado.");
        return "redirect:/clientes";
    }

    private void cargarListas(Model model) {
        model.addAttribute("tiposDocumento", servicio.tiposDocumento());
        model.addAttribute("paises", servicio.paises());
    }
}
