package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.AperturaCajaForm;
import hn.unah.hotelvistamar.dto.CierreCajaForm;
import hn.unah.hotelvistamar.model.TurnoCaja;
import hn.unah.hotelvistamar.service.CajaService;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Apertura y cierre de caja (RF-27, RF-28). */
@Controller
@RequestMapping("/caja")
public class CajaController {

    private final CajaService caja;
    private final hn.unah.hotelvistamar.service.ComprobantePdfService pdf;

    public CajaController(CajaService caja, hn.unah.hotelvistamar.service.ComprobantePdfService pdf) {
        this.caja = caja;
        this.pdf = pdf;
    }

    @GetMapping
    public String miCaja(Model model) {
        if (!model.containsAttribute("apertura")) model.addAttribute("apertura", new AperturaCajaForm());
        if (!model.containsAttribute("cierre")) model.addAttribute("cierre", new CierreCajaForm());
        cargar(model);
        return "caja/mi-caja";
    }

    @PostMapping("/abrir")
    public String abrir(@Valid @ModelAttribute("apertura") AperturaCajaForm form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                caja.abrir(form.getMontoInicial());
                ra.addFlashAttribute("exito", "Turno de caja abierto con un fondo de L " + form.getMontoInicial() + ".");
                return "redirect:/caja";
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        model.addAttribute("cierre", new CierreCajaForm());
        cargar(model);
        return "caja/mi-caja";
    }

    @PostMapping("/cerrar")
    public String cerrar(@Valid @ModelAttribute("cierre") CierreCajaForm form, BindingResult br,
                         Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                TurnoCaja t = caja.cerrar(form.getEfectivoContado(), form.getObservaciones());
                ra.addFlashAttribute("exito", "Turno cerrado. Diferencia: L " + t.getDiferencia() + ".");
                return "redirect:/caja/turnos/" + t.getId();
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        model.addAttribute("apertura", new AperturaCajaForm());
        cargar(model);
        return "caja/mi-caja";
    }

    /** Historial: el administrador ve todos los turnos; el recepcionista solo los suyos. */
    @GetMapping("/turnos")
    public String turnos(Model model, org.springframework.security.core.Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));
        model.addAttribute("turnos", admin ? caja.turnosRecientes() : caja.misTurnos());
        model.addAttribute("todos", admin);
        return "caja/turnos";
    }

    /** Comprobante del turno (arqueo), imprimible. */
    @GetMapping("/turnos/{id}")
    public String comprobante(@PathVariable Integer id, Model model, org.springframework.security.core.Authentication auth) {
        TurnoCaja t = turnoVisible(id, auth);
        model.addAttribute("t", t);
        model.addAttribute("resumen", caja.resumen(t));
        model.addAttribute("pagos", caja.pagosDe(t));
        model.addAttribute("esperado", t.isAbierto() ? caja.efectivoEsperado(t) : t.getEfectivoEsperado());
        return "caja/comprobante";
    }

    /** RF-28 · Comprobante de cierre de caja en PDF. */
    @GetMapping("/turnos/{id}/pdf")
    public org.springframework.http.ResponseEntity<byte[]> comprobantePdf(@PathVariable Integer id,
                                                                         org.springframework.security.core.Authentication auth) {
        TurnoCaja t = turnoVisible(id, auth);
        byte[] archivo = pdf.comprobanteCaja(t, caja.resumen(t), caja.pagosDe(t),
                t.isAbierto() ? caja.efectivoEsperado(t) : t.getEfectivoEsperado());
        return Descargas.pdf(archivo, "cierre-caja-turno-" + t.getId() + ".pdf");
    }

    /** El administrador ve todos los turnos; el recepcionista solo los suyos. */
    private TurnoCaja turnoVisible(Integer id, org.springframework.security.core.Authentication auth) {
        TurnoCaja t = caja.turno(id);
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMINISTRADOR"));
        if (!admin && !t.getUsuario().getUsername().equals(auth.getName()))
            throw new ReglaNegocioException("Solo puede ver sus propios turnos de caja.");
        return t;
    }

    private void cargar(Model model) {
        TurnoCaja t = caja.turnoAbiertoActual().orElse(null);
        model.addAttribute("turno", t);
        if (t != null) {
            model.addAttribute("resumen", caja.resumen(t));
            model.addAttribute("pagos", caja.pagosDe(t));
            model.addAttribute("esperado", caja.efectivoEsperado(t));
        }
    }
}
