package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.ClienteForm;
import hn.unah.hotelvistamar.model.Cliente;
import hn.unah.hotelvistamar.service.ClienteService;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        ClienteForm form = new ClienteForm();
        form.setIdTipoDoc(1);   // DNI
        form.setIdPais(1);      // Honduras
        model.addAttribute("form", form);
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
                          Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Cliente c = servicio.guardar(form);
                ra.addFlashAttribute("exito", "Cliente " + c.getNombreCompleto() + " guardado correctamente.");
                return "redirect:/clientes";
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        cargarListas(model);
        return "clientes/form";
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
