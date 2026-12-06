package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.CheckoutForm;
import hn.unah.hotelvistamar.dto.CotizacionEvento;
import hn.unah.hotelvistamar.dto.EventoForm;
import hn.unah.hotelvistamar.model.*;
import hn.unah.hotelvistamar.service.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Salones de eventos: calendario, cotización, registro, anticipo, comprobante, liquidación y cancelación (RF-12 a RF-16). */
@Controller
@RequestMapping("/eventos")
public class EventoController {

    private final EventoService eventos;
    private final CajaService caja;
    private final FacturacionService facturacion;
    private final ComprobantePdfService pdf;

    public EventoController(EventoService eventos, CajaService caja, FacturacionService facturacion, ComprobantePdfService pdf) {
        this.eventos = eventos;
        this.caja = caja;
        this.facturacion = facturacion;
        this.pdf = pdf;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Integer salon,
                         @RequestParam(required = false) Integer estado,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("eventos", eventos.buscar(q, salon, estado, desde, hasta, pagina));
        model.addAttribute("salones", eventos.salonesActivos());
        model.addAttribute("estados", eventos.estados());
        model.addAttribute("q", q);
        model.addAttribute("fSalon", salon);
        model.addAttribute("fEstado", estado);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "eventos/lista";
    }

    // ------------------------------------------------------------------ RF-12 · calendario

    @GetMapping("/calendario")
    public String calendario(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes,
                             @RequestParam(required = false) Integer salon, Model model) {
        YearMonth m = mes != null ? mes : YearMonth.now();
        String nombreMes = m.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-HN")));
        model.addAttribute("semanas", eventos.calendario(m, salon));
        model.addAttribute("nombreMes", nombreMes.substring(0, 1).toUpperCase() + nombreMes.substring(1));
        model.addAttribute("mes", m.toString());
        model.addAttribute("mesAnterior", m.minusMonths(1).toString());
        model.addAttribute("mesSiguiente", m.plusMonths(1).toString());
        model.addAttribute("salones", eventos.salonesActivos());
        model.addAttribute("fSalon", salon);
        model.addAttribute("hoy", LocalDate.now());
        return "eventos/calendario";
    }

    // ------------------------------------------------------------------ RF-13 / RF-14 · cotizar y registrar

    @GetMapping("/nuevo")
    public String nuevo(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                        @RequestParam(required = false) Integer salon,
                        @RequestParam(required = false) Integer cliente, Model model) {
        EventoForm f = new EventoForm();
        f.setFechaEvento(fecha);
        f.setIdSalon(salon);
        f.setIdCliente(cliente);
        eventos.prepararLineas(f);
        model.addAttribute("form", f);
        cargarFormulario(f, model);
        return "eventos/nuevo";
    }

    @PostMapping("/cotizar")
    public String cotizar(@Valid @ModelAttribute("form") EventoForm f, BindingResult br, Model model) {
        if (!br.hasErrors()) {
            try {
                model.addAttribute("cotizacion", eventos.cotizar(f));
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        eventos.prepararLineas(f);
        cargarFormulario(f, model);
        return "eventos/nuevo";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("form") EventoForm f, BindingResult br, Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                ReservacionSalon r = eventos.registrar(f);
                ra.addFlashAttribute("exito", "Evento " + r.getCodigo() + " registrado como Pendiente. Cobre el anticipo de L "
                        + r.getAnticipoRequerido() + " (más ISV) para confirmarlo.");
                return "redirect:/eventos/" + r.getId();
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        if (!br.hasErrors() || br.getFieldErrorCount() == br.getFieldErrorCount("idCliente")) {
            try {
                model.addAttribute("cotizacion", eventos.cotizar(f));
            } catch (ReglaNegocioException ignorada) {
                // el error ya está en el formulario
            }
        }
        eventos.prepararLineas(f);
        cargarFormulario(f, model);
        return "eventos/nuevo";
    }

    private void cargarFormulario(EventoForm f, Model model) {
        model.addAttribute("salones", eventos.salonesActivos());
        model.addAttribute("tiposEvento", eventos.tiposEvento());
        model.addAttribute("clientes", eventos.clientes());
        Map<Integer, Servicio> porId = eventos.serviciosDeEvento().stream()
                .collect(Collectors.toMap(Servicio::getId, Function.identity()));
        model.addAttribute("serviciosPorId", porId);
        model.addAttribute("ocupados", eventos.ocupadosDelDia(f.getIdSalon(), f.getFechaEvento()));
        model.addAttribute("manana", LocalDate.now().plusDays(1));
    }

    // ------------------------------------------------------------------ detalle, anticipo, saldo y cancelación

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        if (!model.containsAttribute("cobro")) model.addAttribute("cobro", new CheckoutForm());
        cargarDetalle(eventos.evento(id), model);
        return "eventos/detalle";
    }

    @PostMapping("/{id}/anticipo")
    public String anticipo(@PathVariable Integer id, @Valid @ModelAttribute("cobro") CheckoutForm f, BindingResult br,
                           Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Factura factura = eventos.cobrarAnticipo(id, f);
                ra.addFlashAttribute("exito", "Anticipo cobrado con la factura " + factura.getNumero() + " (L " + factura.getTotal()
                        + "). El evento quedó Confirmado." + cambio(f, factura));
                return "redirect:/eventos/" + id;
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        cargarDetalle(eventos.evento(id), model);
        return "eventos/detalle";
    }

    @PostMapping("/{id}/liquidar")
    public String liquidar(@PathVariable Integer id, @Valid @ModelAttribute("cobro") CheckoutForm f, BindingResult br,
                           Model model, RedirectAttributes ra) {
        if (!br.hasErrors()) {
            try {
                Factura factura = eventos.liquidar(id, f);
                ra.addFlashAttribute("exito", "Saldo cobrado con la factura " + factura.getNumero() + " (L " + factura.getTotal()
                        + "). El evento quedó Finalizado." + cambio(f, factura));
                return "redirect:/eventos/" + id;
            } catch (ReglaNegocioException e) {
                Formularios.agregarError(br, e);
            }
        }
        cargarDetalle(eventos.evento(id), model);
        return "eventos/detalle";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Integer id, @RequestParam(required = false) String motivo,
                           @RequestParam(required = false) Integer idMetodo, @RequestParam(required = false) String referencia,
                           RedirectAttributes ra) {
        Cancelacion c = eventos.cancelar(id, motivo, idMetodo, referencia);
        ra.addFlashAttribute("exito", "Evento cancelado. Política: " + c.getPolitica().getDescripcion()
                + ". Reembolso: L " + c.getMontoReembolso() + " · retiene el hotel: L " + c.getMontoRetenido() + ".");
        return "redirect:/eventos/" + id;
    }

    /** RF-15 · Comprobante de la reservación del salón, para imprimir o guardar como PDF. */
    @GetMapping("/{id}/comprobante")
    public String comprobante(@PathVariable Integer id, Model model) {
        ReservacionSalon r = eventos.evento(id);
        model.addAttribute("r", r);
        model.addAttribute("facturas", eventos.facturasDe(id));
        model.addAttribute("cancelacion", eventos.cancelacionDe(id).orElse(null));
        model.addAttribute("isv", FacturacionService.isv(r.getSubtotalEvento()));
        model.addAttribute("totalEvento", r.getSubtotalEvento().add(FacturacionService.isv(r.getSubtotalEvento())));
        return "eventos/comprobante";
    }

    /** RF-15 · Comprobante en PDF para entregar al cliente. */
    @GetMapping("/{id}/comprobante/pdf")
    public org.springframework.http.ResponseEntity<byte[]> comprobantePdf(@PathVariable Integer id) {
        ReservacionSalon r = eventos.evento(id);
        java.math.BigDecimal isv = FacturacionService.isv(r.getSubtotalEvento());
        byte[] archivo = pdf.comprobanteEvento(r, eventos.facturasDe(id), eventos.cancelacionDe(id).orElse(null),
                isv, r.getSubtotalEvento().add(isv));
        return Descargas.pdf(archivo, "comprobante-" + r.getCodigo() + ".pdf");
    }

    private void cargarDetalle(ReservacionSalon r, Model model) {
        model.addAttribute("r", r);
        model.addAttribute("cancelacion", eventos.cancelacionDe(r.getId()).orElse(null));
        model.addAttribute("facturas", eventos.facturasDe(r.getId()));
        model.addAttribute("metodos", caja.metodos());
        model.addAttribute("turno", caja.turnoAbiertoActual().orElse(null));
        model.addAttribute("isvEvento", FacturacionService.isv(r.getSubtotalEvento()));
        java.math.BigDecimal saldo = eventos.saldoPorFacturar(r);
        model.addAttribute("saldo", saldo);
        model.addAttribute("totalAnticipo", r.getAnticipoRequerido().add(FacturacionService.isv(r.getAnticipoRequerido())));
        model.addAttribute("totalSaldo", saldo.add(FacturacionService.isv(saldo)));
        model.addAttribute("hoy", LocalDate.now());
        if (r.esCancelable()) {
            try {
                model.addAttribute("vistaCancelacion", eventos.vistaCancelacion(r));
            } catch (ReglaNegocioException e) {
                model.addAttribute("sinPolitica", e.getMessage());
            }
        }
        try {
            facturacion.validarCaiDisponible();
        } catch (ReglaNegocioException e) {
            model.addAttribute("problemaCai", e.getMessage());
        }
    }

    private String cambio(CheckoutForm f, Factura factura) {
        if (f.getEfectivoRecibido() == null || !MetodoPago.EFECTIVO.equals(facturacion.metodo(f.getIdMetodo()).getNombre())) return "";
        return " Cambio a entregar: L " + f.getEfectivoRecibido().subtract(factura.getTotal()) + ".";
    }
}
