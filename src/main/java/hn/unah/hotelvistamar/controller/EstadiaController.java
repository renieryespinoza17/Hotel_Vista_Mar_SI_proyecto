package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.CheckoutForm;
import hn.unah.hotelvistamar.dto.ConsumoForm;
import hn.unah.hotelvistamar.model.Factura;
import hn.unah.hotelvistamar.model.Reservacion;
import hn.unah.hotelvistamar.model.ReservacionHabitacion;
import hn.unah.hotelvistamar.service.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Recepción: check-in, consumos y check-out (RF-08 a RF-11). Administrador y Recepcionista. */
@Controller
@RequestMapping("/estadias")
public class EstadiaController {

    private final EstadiaService estadias;
    private final CajaService caja;
    private final FacturacionService facturacion;

    public EstadiaController(EstadiaService estadias, CajaService caja, FacturacionService facturacion) {
        this.estadias = estadias;
        this.caja = caja;
        this.facturacion = facturacion;
    }

    @GetMapping
    public String panel(Model model) {
        model.addAttribute("llegadas", estadias.llegadas());
        model.addAttribute("enCasa", estadias.enCasa());
        model.addAttribute("sinLlegar", estadias.sinLlegar());
        model.addAttribute("hoy", java.time.LocalDate.now());
        model.addAttribute("turno", caja.turnoAbiertoActual().orElse(null));
        return "estadias/panel";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        Reservacion r = estadias.reservacion(id);
        if (!model.containsAttribute("consumo")) model.addAttribute("consumo", new ConsumoForm());
        if (!model.containsAttribute("cobro")) model.addAttribute("cobro", new CheckoutForm());
        cargarDetalle(r, model);
        return "estadias/detalle";
    }

    @PostMapping("/{id}/checkin")
    public String checkin(@PathVariable Integer id, RedirectAttributes ra) {
        Reservacion r = estadias.checkin(id);
        BigDecimal recargo = r.getHabitaciones().stream().map(ReservacionHabitacion::getRecargoCheckin)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        ra.addFlashAttribute("exito", "Check-in de " + r.getCliente().getNombreCompleto() + " registrado."
                + (recargo.signum() > 0 ? " Se cargó el recargo por check-in anticipado de L " + recargo + "." : ""));
        return "redirect:/estadias/" + id;
    }

    @PostMapping("/{id}/no-se-presento")
    public String noSePresento(@PathVariable Integer id, RedirectAttributes ra) {
        Reservacion r = estadias.marcarNoSePresento(id);
        ra.addFlashAttribute("exito", "La reservación " + r.getCodigo() + " quedó como \"No se presentó\".");
        return "redirect:/estadias";
    }

    @PostMapping("/{id}/consumos")
    public String agregarConsumo(@PathVariable Integer id, @Valid @ModelAttribute("consumo") ConsumoForm form,
                                 BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                estadias.agregarConsumo(id, form);
                ra.addFlashAttribute("exito", "Consumo cargado a la cuenta.");
                return "redirect:/estadias/" + id + "#consumos";
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        model.addAttribute("cobro", new CheckoutForm());
        cargarDetalle(estadias.reservacion(id), model);
        return "estadias/detalle";
    }

    @PostMapping("/{id}/consumos/{idConsumo}/quitar")
    public String quitarConsumo(@PathVariable Integer id, @PathVariable Integer idConsumo, RedirectAttributes ra) {
        estadias.quitarConsumo(id, idConsumo);
        ra.addFlashAttribute("exito", "Consumo quitado de la cuenta.");
        return "redirect:/estadias/" + id + "#consumos";
    }

    @PostMapping("/{id}/checkout")
    public String checkout(@PathVariable Integer id, @Valid @ModelAttribute("cobro") CheckoutForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Factura f = estadias.checkout(id, form);
                String cambio = "";
                if (form.getEfectivoRecibido() != null && "Efectivo".equals(facturacion.metodo(form.getIdMetodo()).getNombre())) {
                    cambio = " Cambio a entregar: L " + form.getEfectivoRecibido().subtract(f.getTotal()) + ".";
                }
                ra.addFlashAttribute("exito", "Check-out completo. Factura " + f.getNumero() + " por L " + f.getTotal() + "." + cambio
                        + " Las habitaciones quedaron Sucias con su tarea de limpieza.");
                return "redirect:/facturas/" + f.getId();
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        model.addAttribute("consumo", new ConsumoForm());
        cargarDetalle(estadias.reservacion(id), model);
        return "estadias/detalle";
    }

    private void cargarDetalle(Reservacion r, Model model) {
        model.addAttribute("r", r);
        model.addAttribute("consumos", estadias.consumosDe(r));
        model.addAttribute("servicios", estadias.serviciosDeHabitacion());
        model.addAttribute("cuenta", estadias.cuenta(r));
        model.addAttribute("metodos", caja.metodos());
        model.addAttribute("turno", caja.turnoAbiertoActual().orElse(null));
        model.addAttribute("facturas", facturacion.deReservacion(r.getId()));
        model.addAttribute("impedimento", estadias.impedimentoCheckin(r));
        Map<Integer, BigDecimal> recargos = new LinkedHashMap<>();
        for (ReservacionHabitacion rh : r.getHabitaciones()) recargos.put(rh.getId(), estadias.recargoSiEntraAhora(r, rh));
        model.addAttribute("recargos", recargos);
        try {
            facturacion.validarCaiDisponible();
        } catch (ReglaNegocioException e) {
            model.addAttribute("problemaCai", e.getMessage());
        }
    }
}
