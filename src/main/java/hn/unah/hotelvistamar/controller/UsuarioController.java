package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.UsuarioForm;
import hn.unah.hotelvistamar.model.Usuario;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import hn.unah.hotelvistamar.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** RF-02 · Usuarios y roles. Solo Administrador (ver SecurityConfig). */
@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", servicio.listar());
        return "usuarios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new UsuarioForm());
        model.addAttribute("roles", servicio.roles());
        return "usuarios/form";
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        model.addAttribute("form", servicio.aFormulario(servicio.buscar(id)));
        model.addAttribute("roles", servicio.roles());
        return "usuarios/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") UsuarioForm form, BindingResult br,
                          Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Usuario u = servicio.guardar(form);
                ra.addFlashAttribute("exito", "Usuario " + u.getUsername() + " guardado correctamente.");
                return "redirect:/usuarios";
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        form.setPassword(null);
        form.setConfirmarPassword(null);
        model.addAttribute("roles", servicio.roles());
        return "usuarios/form";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id, RedirectAttributes ra) {
        Usuario u = servicio.cambiarEstado(id);
        ra.addFlashAttribute("exito", "El usuario " + u.getUsername() + " ahora está "
                + (Boolean.TRUE.equals(u.getActivo()) ? "activo." : "desactivado."));
        return "redirect:/usuarios";
    }
}
