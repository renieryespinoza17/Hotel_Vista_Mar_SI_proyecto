package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.model.Factura;
import hn.unah.hotelvistamar.service.FacturacionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

/** Consulta, impresión y anulación de facturas (RF-11, RF-34). */
@Controller
@RequestMapping("/facturas")
public class FacturaController {

    private final FacturacionService servicio;

    public FacturaController(FacturacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) String estado,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("facturas", servicio.buscar(q, estado, desde, hasta, pagina));
        model.addAttribute("q", q);
        model.addAttribute("fEstado", estado);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "facturas/lista";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        Factura f = servicio.factura(id);
        model.addAttribute("f", f);
        model.addAttribute("pagos", servicio.pagosDe(f));
        return "facturas/detalle";
    }

    /** Solo el administrador (regla en SecurityConfig). La factura se conserva con estado Anulada. */
    @PostMapping("/{id}/anular")
    public String anular(@PathVariable Integer id, @RequestParam(required = false) String motivo, RedirectAttributes ra) {
        Factura f = servicio.anular(id, motivo);
        ra.addFlashAttribute("exito", "Factura " + f.getNumero() + " anulada.");
        return "redirect:/facturas/" + id;
    }
}
