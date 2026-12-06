package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.*;
import hn.unah.hotelvistamar.model.*;
import hn.unah.hotelvistamar.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Salones de eventos (RF-12 a RF-16).
 *
 * Reglas:
 *  - el evento se reserva desde el día siguiente y hasta un año antes; horario entre 06:00 y 23:30, en bloques de media hora,
 *    de 1 a 16 horas; los invitados no pueden pasar la capacidad del salón;
 *  - el salón no puede tener otro evento que se cruce en horario (también lo valida el trigger trg_res_salon_validar);
 *  - los servicios deben ser de la categoría de eventos y estar activos; los "por persona" no pasan del número de invitados
 *    y los "por evento" se contratan una sola vez;
 *  - el anticipo es el 50 % del subtotal (salón + servicios); al cobrarlo se emite factura de anticipo y el evento queda Confirmado;
 *  - el día del evento (o después) se cobra el saldo con la factura final y el evento queda Finalizado;
 *  - al cancelar se aplica la política de eventos según los días de anticipación y se devuelve el porcentaje de lo pagado.
 */
@Service
public class EventoService {

    public static final BigDecimal PORCENTAJE_ANTICIPO = new BigDecimal("50");
    public static final LocalTime HORA_MINIMA = LocalTime.of(6, 0);
    public static final LocalTime HORA_MAXIMA = LocalTime.of(23, 30);
    public static final int HORAS_MINIMAS = 1;
    public static final int HORAS_MAXIMAS = 16;
    private static final BigDecimal CIEN = new BigDecimal("100");

    private final ReservacionSalonRepository eventos;
    private final SalonRepository salones;
    private final TipoEventoRepository tiposEvento;
    private final ClienteRepository clientes;
    private final ServicioRepository servicios;
    private final EstadoReservacionRepository estados;
    private final PoliticaCancelacionRepository politicas;
    private final CancelacionRepository cancelaciones;
    private final FacturacionService facturacion;
    private final CajaService caja;
    private final JdbcTemplate jdbc;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public EventoService(ReservacionSalonRepository eventos, SalonRepository salones, TipoEventoRepository tiposEvento,
                         ClienteRepository clientes, ServicioRepository servicios, EstadoReservacionRepository estados,
                         PoliticaCancelacionRepository politicas, CancelacionRepository cancelaciones,
                         FacturacionService facturacion, CajaService caja, JdbcTemplate jdbc,
                         BitacoraService bitacora, SesionService sesion) {
        this.eventos = eventos;
        this.salones = salones;
        this.tiposEvento = tiposEvento;
        this.clientes = clientes;
        this.servicios = servicios;
        this.estados = estados;
        this.politicas = politicas;
        this.cancelaciones = cancelaciones;
        this.facturacion = facturacion;
        this.caja = caja;
        this.jdbc = jdbc;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    // =================================================================== consultas

    public Page<ReservacionSalon> buscar(String q, Integer idSalon, Integer idEstado, LocalDate desde, LocalDate hasta, int pagina) {
        return eventos.buscar(Textos.limpiar(q), idSalon, idEstado, desde, hasta,
                PageRequest.of(Math.max(pagina, 0), 12, Sort.by(Sort.Direction.DESC, "fechaEvento").and(Sort.by("horaInicio"))));
    }

    public ReservacionSalon evento(Integer id) {
        return eventos.findById(id).orElseThrow(() -> new ReglaNegocioException("El evento no existe."));
    }

    public List<Salon> salonesActivos() {
        return salones.findAll(Sort.by("nombre")).stream().filter(s -> Boolean.TRUE.equals(s.getActivo())).toList();
    }

    public List<TipoEvento> tiposEvento() { return tiposEvento.findAll(Sort.by("nombre")); }

    public List<Cliente> clientes() { return clientes.findAll(Sort.by("apellido", "nombre")); }

    public List<EstadoReservacion> estados() { return estados.findAll(Sort.by("id")); }

    /** Servicios de decoración, catering y audiovisual activos. */
    public List<Servicio> serviciosDeEvento() {
        return servicios.listarOrdenados().stream()
                .filter(s -> Boolean.TRUE.equals(s.getActivo()) && CategoriaServicio.EVENTO.equals(s.getCategoria().getAplicaA()))
                .toList();
    }

    /** Arma una línea por cada servicio de eventos, conservando las cantidades que ya traía el formulario. */
    public void prepararLineas(EventoForm f) {
        Map<Integer, BigDecimal> previas = new HashMap<>();
        for (LineaServicio l : f.getServicios()) if (l.getIdServicio() != null) previas.put(l.getIdServicio(), l.getCantidad());
        List<LineaServicio> lineas = new ArrayList<>();
        for (Servicio s : serviciosDeEvento()) lineas.add(new LineaServicio(s.getId(), previas.get(s.getId())));
        f.setServicios(lineas);
    }

    public Optional<Cancelacion> cancelacionDe(Integer idEvento) { return cancelaciones.findByReservacionSalon_Id(idEvento); }

    public List<Factura> facturasDe(Integer idEvento) { return facturacion.deEvento(idEvento); }

    /** Eventos del salón en un día, para ver qué horas están ocupadas. */
    public List<ReservacionSalon> ocupadosDelDia(Integer idSalon, LocalDate fecha) {
        if (idSalon == null || fecha == null) return List.of();
        return eventos.vigentesEntre(fecha, fecha, idSalon);
    }

    // =================================================================== RF-12 · calendario

    /** Semanas del mes (lunes a domingo) con los eventos de cada día. */
    public List<List<DiaCalendario>> calendario(YearMonth mes, Integer idSalon) {
        LocalDate primero = mes.atDay(1);
        LocalDate ultimo = mes.atEndOfMonth();
        Map<LocalDate, List<ReservacionSalon>> porDia = new HashMap<>();
        for (ReservacionSalon r : eventos.vigentesEntre(primero, ultimo, idSalon))
            porDia.computeIfAbsent(r.getFechaEvento(), k -> new ArrayList<>()).add(r);

        LocalDate hoy = LocalDate.now();
        List<List<DiaCalendario>> semanas = new ArrayList<>();
        List<DiaCalendario> semana = new ArrayList<>();
        for (int i = 1; i < primero.getDayOfWeek().getValue(); i++) semana.add(new DiaCalendario(null, List.of(), true));
        for (LocalDate d = primero; !d.isAfter(ultimo); d = d.plusDays(1)) {
            semana.add(new DiaCalendario(d, porDia.getOrDefault(d, List.of()), d.isBefore(hoy)));
            if (semana.size() == 7) {
                semanas.add(semana);
                semana = new ArrayList<>();
            }
        }
        if (!semana.isEmpty()) {
            while (semana.size() < 7) semana.add(new DiaCalendario(null, List.of(), true));
            semanas.add(semana);
        }
        return semanas;
    }

    // =================================================================== RF-13 · cotizar

    public CotizacionEvento cotizar(EventoForm f) {
        Salon salon = salones.findById(f.getIdSalon())
                .orElseThrow(() -> new ReglaNegocioException("idSalon", "Seleccione un salón válido."));
        if (!Boolean.TRUE.equals(salon.getActivo()))
            throw new ReglaNegocioException("idSalon", "El salón " + salon.getNombre() + " no está disponible (inactivo).");
        validarFechaYHorario(f.getFechaEvento(), f.getHoraInicio(), f.getHoraFin());
        if (f.getNumInvitados() > salon.getCapacidad())
            throw new ReglaNegocioException("numInvitados", "El " + salon.getNombre() + " tiene capacidad para "
                    + salon.getCapacidad() + " personas.");

        BigDecimal horas = BigDecimal.valueOf(Duration.between(f.getHoraInicio(), f.getHoraFin()).toMinutes())
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        BigDecimal subtotalSalon = salon.getPrecioHora().multiply(horas).setScale(2, RoundingMode.HALF_UP);

        List<ReservacionSalonServicio> lineas = new ArrayList<>();
        Set<Integer> vistos = new HashSet<>();
        for (int i = 0; i < f.getServicios().size(); i++) {
            LineaServicio l = f.getServicios().get(i);
            if (!l.isContratado()) continue;
            if (l.getIdServicio() == null || !vistos.add(l.getIdServicio())) continue;
            String campo = "servicios[" + i + "].cantidad";
            Servicio s = servicios.findById(l.getIdServicio())
                    .orElseThrow(() -> new ReglaNegocioException(campo, "El servicio no existe."));
            if (!Boolean.TRUE.equals(s.getActivo()) || !CategoriaServicio.EVENTO.equals(s.getCategoria().getAplicaA()))
                throw new ReglaNegocioException(campo, s.getNombre() + " no se puede contratar para un evento.");
            String unidad = s.getUnidad() == null ? "" : s.getUnidad().toLowerCase();
            if (unidad.contains("persona")) {
                if (l.getCantidad().stripTrailingZeros().scale() > 0)
                    throw new ReglaNegocioException(campo, "Se cobra por persona: use un número entero.");
                if (l.getCantidad().intValue() > f.getNumInvitados())
                    throw new ReglaNegocioException(campo, "No puede pasar del número de invitados (" + f.getNumInvitados() + ").");
            } else if (unidad.contains("evento") && l.getCantidad().compareTo(BigDecimal.ONE) != 0) {
                throw new ReglaNegocioException(campo, "Se cobra por evento: la cantidad es 1.");
            }
            ReservacionSalonServicio rs = new ReservacionSalonServicio();
            rs.setServicio(s);
            rs.setCantidad(l.getCantidad());
            rs.setPrecioUnitario(s.getPrecio());
            rs.setSubtotal(s.getPrecio().multiply(l.getCantidad()).setScale(2, RoundingMode.HALF_UP));
            lineas.add(rs);
        }
        BigDecimal subtotal = lineas.stream().map(ReservacionSalonServicio::getSubtotal).reduce(subtotalSalon, BigDecimal::add);
        BigDecimal isv = FacturacionService.isv(subtotal);
        BigDecimal anticipo = subtotal.multiply(PORCENTAJE_ANTICIPO).divide(CIEN, 2, RoundingMode.HALF_UP);
        return new CotizacionEvento(salon, horas, subtotalSalon, lineas, subtotal, isv, subtotal.add(isv), anticipo);
    }

    private void validarFechaYHorario(LocalDate fecha, LocalTime inicio, LocalTime fin) {
        LocalDate hoy = LocalDate.now();
        if (!fecha.isAfter(hoy))
            throw new ReglaNegocioException("fechaEvento", "Los eventos se reservan con al menos un día de anticipación.");
        if (fecha.isAfter(hoy.plusYears(1)))
            throw new ReglaNegocioException("fechaEvento", "Solo se reciben eventos hasta un año adelante.");
        if (inicio.isBefore(HORA_MINIMA) || fin.isAfter(HORA_MAXIMA))
            throw new ReglaNegocioException("horaInicio", "El horario de los salones es de 06:00 a 23:30.");
        if (!fin.isAfter(inicio))
            throw new ReglaNegocioException("horaFin", "La hora de fin debe ser después de la hora de inicio.");
        if (inicio.getMinute() % 30 != 0 || fin.getMinute() % 30 != 0)
            throw new ReglaNegocioException("horaInicio", "Use horas en punto o medias horas (por ejemplo 14:00 o 14:30).");
        long minutos = Duration.between(inicio, fin).toMinutes();
        if (minutos < HORAS_MINIMAS * 60L)
            throw new ReglaNegocioException("horaFin", "El evento debe durar al menos " + HORAS_MINIMAS + " hora.");
        if (minutos > HORAS_MAXIMAS * 60L)
            throw new ReglaNegocioException("horaFin", "El evento no puede durar más de " + HORAS_MAXIMAS + " horas.");
    }

    // =================================================================== RF-14 · registrar

    @Transactional
    public ReservacionSalon registrar(EventoForm f) {
        if (f.getIdCliente() == null)
            throw new ReglaNegocioException("idCliente", "Seleccione el cliente (si es nuevo, regístrelo primero en Clientes).");
        Cliente cliente = clientes.findById(f.getIdCliente())
                .orElseThrow(() -> new ReglaNegocioException("idCliente", "El cliente no existe."));
        TipoEvento tipo = tiposEvento.findById(f.getIdTipoEvento())
                .orElseThrow(() -> new ReglaNegocioException("idTipoEvento", "Seleccione un tipo de evento válido."));
        CotizacionEvento c = cotizar(f);
        List<ReservacionSalon> cruces = eventos.traslapes(c.getSalon().getId(), f.getFechaEvento(), f.getHoraInicio(), f.getHoraFin());
        if (!cruces.isEmpty()) {
            ReservacionSalon otro = cruces.get(0);
            throw new ReglaNegocioException("horaInicio", "El " + c.getSalon().getNombre() + " ya está reservado de "
                    + otro.getHoraInicio() + " a " + otro.getHoraFin() + " (" + otro.getCodigo() + ").");
        }

        ReservacionSalon r = new ReservacionSalon();
        r.setCodigo(siguienteCodigo());
        r.setSalon(c.getSalon());
        r.setCliente(cliente);
        r.setTipoEvento(tipo);
        r.setEstado(estado(EstadoReservacion.PENDIENTE));
        r.setUsuario(sesion.usuarioActual());
        r.setFechaEvento(f.getFechaEvento());
        r.setHoraInicio(f.getHoraInicio());
        r.setHoraFin(f.getHoraFin());
        r.setNumInvitados(f.getNumInvitados());
        r.setPrecioHora(c.getSalon().getPrecioHora());
        r.setSubtotalSalon(c.getSubtotalSalon());
        r.setAnticipoRequerido(c.getAnticipo());
        r.setObservaciones(Textos.limpiar(f.getObservaciones()));
        c.getServicios().forEach(r::agregarServicio);
        r = eventos.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "CREAR", "reservacion_salon", r.getId(),
                r.getCodigo() + " · " + c.getSalon().getNombre() + " · " + r.getFechaEvento() + " " + r.getHoraInicio() + "-" + r.getHoraFin()
                        + " · subtotal L " + c.getSubtotal());
        return r;
    }

    private String siguienteCodigo() {
        String prefijo = "EV-" + Year.now().getValue() + "-";
        Integer ultimo = jdbc.queryForObject(
                "SELECT COALESCE(MAX(CAST(SUBSTRING(codigo, 9) AS UNSIGNED)), 0) FROM reservacion_salon WHERE codigo LIKE ?",
                Integer.class, prefijo + "%");
        return prefijo + String.format("%04d", (ultimo == null ? 0 : ultimo) + 1);
    }

    // =================================================================== RF-14 / RF-15 · anticipo y confirmación

    /** Cobra el anticipo, emite la factura de anticipo y confirma el evento. */
    @Transactional
    public Factura cobrarAnticipo(Integer id, CheckoutForm f) {
        ReservacionSalon r = evento(id);
        if (!EstadoReservacion.PENDIENTE.equals(r.getEstado().getNombre()))
            throw new ReglaNegocioException("El anticipo se cobra a eventos en estado Pendiente.");
        if (!r.getFechaEvento().isAfter(LocalDate.now()))
            throw new ReglaNegocioException("La fecha del evento ya llegó; cancele o reprograme el evento.");
        BigDecimal anticipo = r.getAnticipoRequerido();
        List<FacturaDetalle> lineas = List.of(new FacturaDetalle(FacturaDetalle.SALON,
                "Anticipo " + PORCENTAJE_ANTICIPO.intValue() + " % evento " + r.getCodigo() + " · " + r.getSalon().getNombre(),
                BigDecimal.ONE, anticipo, anticipo));
        Factura factura = cobrar(r, Factura.ANTICIPO, lineas, f);
        r.setEstado(estado(EstadoReservacion.CONFIRMADA));
        eventos.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "CONFIRMAR", "reservacion_salon", r.getId(),
                r.getCodigo() + " confirmado · anticipo factura " + factura.getNumero() + " L " + factura.getTotal());
        return factura;
    }

    /** Subtotal (sin ISV) que falta facturar: subtotal del evento menos los anticipos vigentes. */
    public BigDecimal saldoPorFacturar(ReservacionSalon r) {
        BigDecimal anticipos = facturasDe(r.getId()).stream()
                .filter(x -> !x.isAnulada() && Factura.ANTICIPO.equals(x.getTipo()))
                .map(Factura::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return r.getSubtotalEvento().subtract(anticipos).max(BigDecimal.ZERO);
    }

    /** El día del evento o después: cobra el saldo con la factura final y cierra el evento. */
    @Transactional
    public Factura liquidar(Integer id, CheckoutForm f) {
        ReservacionSalon r = evento(id);
        if (!EstadoReservacion.CONFIRMADA.equals(r.getEstado().getNombre()))
            throw new ReglaNegocioException("Solo se liquidan eventos Confirmados (con el anticipo pagado).");
        if (LocalDate.now().isBefore(r.getFechaEvento()))
            throw new ReglaNegocioException("El saldo se cobra el día del evento (" + r.getFechaEvento() + ") o después.");
        BigDecimal saldo = saldoPorFacturar(r);
        if (saldo.signum() <= 0)
            throw new ReglaNegocioException("El evento no tiene saldo pendiente.");
        List<FacturaDetalle> lineas = List.of(new FacturaDetalle(FacturaDetalle.SALON,
                "Saldo evento " + r.getCodigo() + " · " + r.getSalon().getNombre() + " " + r.getHoras() + " h y servicios",
                BigDecimal.ONE, saldo, saldo));
        Factura factura = cobrar(r, Factura.FINAL, lineas, f);
        r.setEstado(estado(EstadoReservacion.FINALIZADA));
        eventos.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "FINALIZAR", "reservacion_salon", r.getId(),
                r.getCodigo() + " liquidado · factura " + factura.getNumero() + " L " + factura.getTotal());
        return factura;
    }

    private Factura cobrar(ReservacionSalon r, String tipo, List<FacturaDetalle> lineas, CheckoutForm f) {
        caja.turnoObligatorio();
        MetodoPago metodo = facturacion.metodo(f.getIdMetodo());
        Factura factura = facturacion.emitir(r.getCliente(), null, r, tipo, lineas, BigDecimal.ZERO);
        if (MetodoPago.EFECTIVO.equals(metodo.getNombre())
                && (f.getEfectivoRecibido() == null || f.getEfectivoRecibido().compareTo(factura.getTotal()) < 0))
            throw new ReglaNegocioException("efectivoRecibido", "El efectivo recibido debe cubrir el total de L " + factura.getTotal() + ".");
        facturacion.cobrar(factura, metodo, factura.getTotal(), f.getReferencia());
        return factura;
    }

    // =================================================================== RF-16 · cancelar

    /** Calcula sin guardar la política que aplica y cuánto se devolvería si se cancela hoy. */
    public VistaCancelacion vistaCancelacion(ReservacionSalon r) {
        long dias = Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), r.getFechaEvento()));
        PoliticaCancelacion politica = politicas.activasDe(CategoriaServicio.EVENTO).stream()
                .filter(p -> dias >= p.getDiasMinAnticipacion()).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("No hay una política de cancelación activa para eventos. "
                        + "Regístrela en Administración → Políticas de cancelación."));
        BigDecimal pagado = montoPagado(r.getId());
        BigDecimal reembolso = pagado.multiply(politica.getPorcentajeReembolso()).divide(CIEN, 2, RoundingMode.HALF_UP);
        return new VistaCancelacion(dias, politica, pagado, reembolso, pagado.subtract(reembolso));
    }

    private BigDecimal montoPagado(Integer idEvento) {
        BigDecimal m = jdbc.queryForObject("""
                SELECT COALESCE(SUM(CASE WHEN p.tipo = 'Cobro' THEN p.monto ELSE -p.monto END), 0)
                  FROM pago p JOIN factura f ON f.id_factura = p.id_factura
                 WHERE f.id_res_salon = ? AND f.estado = 'Emitida'""", BigDecimal.class, idEvento);
        return m == null ? BigDecimal.ZERO : m.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Cancela el evento. Si corresponde reembolso, se registra como pago de tipo Reembolso contra la factura
     * de anticipo, en el turno de caja abierto (el efectivo devuelto sale de la caja).
     */
    @Transactional
    public Cancelacion cancelar(Integer id, String motivo, Integer idMetodo, String referencia) {
        ReservacionSalon r = evento(id);
        if (!r.esCancelable())
            throw new ReglaNegocioException("El evento " + r.getCodigo() + " está " + r.getEstado().getNombre() + " y ya no se puede cancelar.");
        String m = Textos.limpiar(motivo);
        if (m == null || m.length() < 5)
            throw new ReglaNegocioException("Escriba el motivo de la cancelación (mínimo 5 caracteres).");
        if (m.length() > 200) m = m.substring(0, 200);

        VistaCancelacion v = vistaCancelacion(r);
        MetodoPago metodo = null;
        if (v.getReembolso().signum() > 0) {
            if (idMetodo == null)
                throw new ReglaNegocioException("Seleccione cómo se devuelve el reembolso de L " + v.getReembolso() + ".");
            metodo = facturacion.metodo(idMetodo);
            caja.turnoObligatorio();
        }

        Cancelacion c = new Cancelacion();
        c.setReservacionSalon(r);
        c.setPolitica(v.getPolitica());
        c.setUsuario(sesion.usuarioActual());
        c.setMotivo(m);
        c.setMontoPagado(v.getMontoPagado());
        c.setMontoReembolso(v.getReembolso());
        c.setMontoRetenido(v.getRetenido());
        c = cancelaciones.save(c);

        if (metodo != null) {
            Factura anticipo = facturasDe(r.getId()).stream()
                    .filter(x -> !x.isAnulada() && Factura.ANTICIPO.equals(x.getTipo()))
                    .reduce((a, b) -> b)
                    .orElseThrow(() -> new ReglaNegocioException("No se encontró la factura de anticipo para registrar el reembolso."));
            facturacion.reembolsar(anticipo, metodo, v.getReembolso(), referencia, c);
        }

        r.setEstado(estado(EstadoReservacion.CANCELADA));
        eventos.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "CANCELAR", "reservacion_salon", id,
                r.getCodigo() + " cancelado · pagado L " + v.getMontoPagado() + " · reembolso L " + v.getReembolso()
                        + " · retenido L " + v.getRetenido() + " · motivo: " + m);
        return c;
    }

    private EstadoReservacion estado(String nombre) {
        return estados.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("Falta el estado de reservación " + nombre));
    }
}
