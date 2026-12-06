package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.CheckoutForm;
import hn.unah.hotelvistamar.dto.ConsumoForm;
import hn.unah.hotelvistamar.dto.Cuenta;
import hn.unah.hotelvistamar.model.*;
import hn.unah.hotelvistamar.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Estadías: check-in (RF-08), consumos (RF-09) y check-out con cobro y factura (RF-10, RF-11).
 *
 * Reglas:
 *  - el check-in se hace el día de llegada (o después, si el huésped llega tarde) y antes de la fecha de salida;
 *  - todas las habitaciones de la reservación deben estar Disponibles (limpias y sin mantenimiento);
 *  - si el huésped entra el día de llegada antes de las 15:00 se cobra el recargo de check-in anticipado del tipo;
 *  - los consumos solo se cargan mientras la reservación está En curso y con servicios de habitación activos;
 *  - el check-out exige turno de caja abierto, CAI vigente y el pago completo; todo se guarda en una sola transacción;
 *  - al salir, cada habitación queda Sucia con su tarea de limpieza creada automáticamente (RF-23).
 */
@Service
public class EstadiaService {

    public static final LocalTime HORA_CHECKIN = LocalTime.of(15, 0);

    private final ReservacionRepository reservaciones;
    private final EstadoReservacionRepository estadosReservacion;
    private final EstadoHabitacionRepository estadosHabitacion;
    private final HabitacionRepository habitaciones;
    private final ServicioRepository servicios;
    private final ConsumoServicioRepository consumos;
    private final FacturacionService facturacion;
    private final CajaService caja;
    private final TareaService tareas;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public EstadiaService(ReservacionRepository reservaciones, EstadoReservacionRepository estadosReservacion,
                          EstadoHabitacionRepository estadosHabitacion, HabitacionRepository habitaciones,
                          ServicioRepository servicios, ConsumoServicioRepository consumos,
                          FacturacionService facturacion, CajaService caja, TareaService tareas,
                          BitacoraService bitacora, SesionService sesion) {
        this.reservaciones = reservaciones;
        this.estadosReservacion = estadosReservacion;
        this.estadosHabitacion = estadosHabitacion;
        this.habitaciones = habitaciones;
        this.servicios = servicios;
        this.consumos = consumos;
        this.facturacion = facturacion;
        this.caja = caja;
        this.tareas = tareas;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    // =================================================================== panel

    /** Reservaciones que pueden hacer check-in hoy (incluye llegadas atrasadas que aún no llegan a su salida). */
    public List<Reservacion> llegadas() {
        return reservaciones.vigentesHoy(List.of(EstadoReservacion.PENDIENTE, EstadoReservacion.CONFIRMADA), LocalDate.now());
    }

    /** Huéspedes en el hotel. */
    public List<Reservacion> enCasa() {
        return reservaciones.porEstado(EstadoReservacion.EN_CURSO);
    }

    /** Reservaciones cuya salida ya llegó y nunca hicieron check-in: se marcan como "No se presentó". */
    public List<Reservacion> sinLlegar() {
        return reservaciones.sinLlegar(LocalDate.now());
    }

    public Reservacion reservacion(Integer id) {
        return reservaciones.findById(id).orElseThrow(() -> new ReglaNegocioException("La reservación no existe."));
    }

    public List<ConsumoServicio> consumosDe(Reservacion r) {
        return consumos.deReservacion(r.getId());
    }

    /** Servicios que se pueden cargar a una habitación (categoría de habitación y activos). */
    public List<Servicio> serviciosDeHabitacion() {
        return servicios.listarOrdenados().stream()
                .filter(s -> Boolean.TRUE.equals(s.getActivo())
                        && CategoriaServicio.HABITACION.equals(s.getCategoria().getAplicaA()))
                .toList();
    }

    /** Explica por qué no se puede hacer check-in hoy, o null si sí se puede. */
    public String impedimentoCheckin(Reservacion r) {
        String e = r.getEstado().getNombre();
        if (!EstadoReservacion.PENDIENTE.equals(e) && !EstadoReservacion.CONFIRMADA.equals(e))
            return "La reservación está " + e + ".";
        LocalDate hoy = LocalDate.now();
        if (hoy.isBefore(r.getFechaEntrada()))
            return "La llegada es el " + r.getFechaEntrada() + "; el check-in no se puede adelantar de día.";
        if (!hoy.isBefore(r.getFechaSalida()))
            return "La fecha de salida ya pasó; márquela como \"No se presentó\".";
        for (ReservacionHabitacion rh : r.getHabitaciones()) {
            String eh = rh.getHabitacion().getEstado().getNombre();
            if (!EstadoHabitacion.DISPONIBLE.equals(eh))
                return "La habitación " + rh.getHabitacion().getNumero() + " está " + eh
                        + ". Debe estar Disponible (limpia) para entregarla.";
        }
        return null;
    }

    /** Recargo que se cobraría si el check-in se hace en este momento. */
    public BigDecimal recargoSiEntraAhora(Reservacion r, ReservacionHabitacion rh) {
        boolean anticipado = LocalDate.now().equals(r.getFechaEntrada()) && LocalTime.now().isBefore(HORA_CHECKIN);
        BigDecimal recargo = rh.getHabitacion().getTipo().getRecargoCheckin();
        return anticipado && recargo != null ? recargo : BigDecimal.ZERO;
    }

    // =================================================================== RF-08 · check-in

    @Transactional
    public Reservacion checkin(Integer idReservacion) {
        Reservacion r = reservacion(idReservacion);
        String impedimento = impedimentoCheckin(r);
        if (impedimento != null) throw new ReglaNegocioException(impedimento);

        EstadoHabitacion ocupada = estadoHabitacion(EstadoHabitacion.OCUPADA);
        LocalDateTime ahora = LocalDateTime.now();
        BigDecimal recargos = BigDecimal.ZERO;
        for (ReservacionHabitacion rh : r.getHabitaciones()) {
            BigDecimal recargo = recargoSiEntraAhora(r, rh);
            rh.setRecargoCheckin(recargo);
            rh.setCheckinReal(ahora);
            recargos = recargos.add(recargo);
            Habitacion h = rh.getHabitacion();
            h.setEstado(ocupada);
            habitaciones.save(h);
        }
        r.setEstado(estadoReservacion(EstadoReservacion.EN_CURSO));
        reservaciones.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "CHECKIN", "reservacion", r.getId(),
                r.getCodigo() + " · habitaciones " + numeros(r) + (recargos.signum() > 0 ? " · recargo L " + recargos : ""));
        return r;
    }

    /** RF-32 · La reservación nunca llegó: libera las habitaciones para otras reservas. */
    @Transactional
    public Reservacion marcarNoSePresento(Integer idReservacion) {
        Reservacion r = reservacion(idReservacion);
        String e = r.getEstado().getNombre();
        if (!EstadoReservacion.PENDIENTE.equals(e) && !EstadoReservacion.CONFIRMADA.equals(e))
            throw new ReglaNegocioException("Solo se marcan reservaciones Pendientes o Confirmadas.");
        if (!LocalDate.now().isAfter(r.getFechaEntrada()))
            throw new ReglaNegocioException("Todavía es el día de llegada; espere al día siguiente para marcarla.");
        r.setEstado(estadoReservacion(EstadoReservacion.NO_SE_PRESENTO));
        reservaciones.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "NO_SE_PRESENTO", "reservacion", r.getId(), r.getCodigo());
        return r;
    }

    // =================================================================== RF-09 · consumos

    @Transactional
    public ConsumoServicio agregarConsumo(Integer idReservacion, ConsumoForm f) {
        Reservacion r = reservacion(idReservacion);
        exigirEnCurso(r);
        ReservacionHabitacion rh = r.getHabitaciones().stream()
                .filter(x -> x.getId().equals(f.getIdResHab())).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("idResHab", "La habitación no pertenece a esta reservación."));
        Servicio s = servicios.findById(f.getIdServicio())
                .orElseThrow(() -> new ReglaNegocioException("idServicio", "El servicio no existe."));
        if (!Boolean.TRUE.equals(s.getActivo()))
            throw new ReglaNegocioException("idServicio", "El servicio " + s.getNombre() + " está inactivo.");
        if (!CategoriaServicio.HABITACION.equals(s.getCategoria().getAplicaA()))
            throw new ReglaNegocioException("idServicio", "El servicio " + s.getNombre() + " es para eventos, no para habitaciones.");

        ConsumoServicio c = new ConsumoServicio();
        c.setReservacionHabitacion(rh);
        c.setServicio(s);
        c.setUsuario(sesion.usuarioActual());
        c.setCantidad(f.getCantidad());
        c.setPrecioUnitario(s.getPrecio());
        c.setSubtotal(s.getPrecio().multiply(f.getCantidad()).setScale(2, RoundingMode.HALF_UP));
        c = consumos.save(c);
        bitacora.registrar(sesion.idUsuarioActual(), "CREAR", "consumo_servicio", c.getId(),
                r.getCodigo() + " · hab. " + rh.getHabitacion().getNumero() + " · " + f.getCantidad() + " × " + s.getNombre());
        return c;
    }

    @Transactional
    public void quitarConsumo(Integer idReservacion, Integer idConsumo) {
        Reservacion r = reservacion(idReservacion);
        exigirEnCurso(r);
        ConsumoServicio c = consumos.findById(idConsumo)
                .filter(x -> x.getReservacionHabitacion().getReservacion().getId().equals(idReservacion))
                .orElseThrow(() -> new ReglaNegocioException("El consumo no pertenece a esta reservación."));
        consumos.delete(c);
        bitacora.registrar(sesion.idUsuarioActual(), "ELIMINAR", "consumo_servicio", idConsumo,
                r.getCodigo() + " · se quitó " + c.getCantidad() + " × " + c.getServicio().getNombre());
    }

    // =================================================================== RF-11 · cuenta

    /** Arma las líneas de la factura: alojamiento por habitación, recargos y consumos. */
    public Cuenta cuenta(Reservacion r) {
        List<FacturaDetalle> lineas = new ArrayList<>();
        BigDecimal baseTurismo = BigDecimal.ZERO;
        long noches = r.getNoches();
        for (ReservacionHabitacion rh : r.getHabitaciones()) {
            Habitacion h = rh.getHabitacion();
            BigDecimal sub = rh.getSubtotalAlojamiento();
            // si todas las noches costaron lo mismo se muestra "N noches × precio"; si hubo temporada mixta, una sola línea
            boolean uniforme = rh.getPrecioNoche().multiply(BigDecimal.valueOf(noches)).compareTo(sub) == 0;
            lineas.add(new FacturaDetalle(FacturaDetalle.ALOJAMIENTO,
                    "Hab. " + h.getNumero() + " " + h.getTipo().getNombre() + ", " + noches + (noches == 1 ? " noche" : " noches"),
                    uniforme ? BigDecimal.valueOf(noches) : BigDecimal.ONE,
                    uniforme ? rh.getPrecioNoche() : sub, sub));
            baseTurismo = baseTurismo.add(sub);
            if (rh.getRecargoCheckin() != null && rh.getRecargoCheckin().signum() > 0) {
                lineas.add(new FacturaDetalle(FacturaDetalle.RECARGO, "Check-in anticipado hab. " + h.getNumero(),
                        BigDecimal.ONE, rh.getRecargoCheckin(), rh.getRecargoCheckin()));
            }
        }
        for (ConsumoServicio c : consumosDe(r)) {
            lineas.add(new FacturaDetalle(FacturaDetalle.SERVICIO,
                    c.getServicio().getNombre() + " (hab. " + c.getReservacionHabitacion().getHabitacion().getNumero() + ")",
                    c.getCantidad(), c.getPrecioUnitario(), c.getSubtotal()));
        }
        BigDecimal subtotal = lineas.stream().map(FacturaDetalle::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal isv = FacturacionService.isv(subtotal);
        BigDecimal turismo = FacturacionService.turismo(baseTurismo);
        return new Cuenta(lineas, subtotal, baseTurismo, isv, turismo, subtotal.add(isv).add(turismo));
    }

    // =================================================================== RF-10 · check-out

    /**
     * Cobra la cuenta, emite la factura con el CAI, registra el pago en el turno abierto,
     * libera las habitaciones (quedan Sucias para limpieza) y finaliza la reservación. Todo o nada (RNF-12).
     */
    @Transactional
    public Factura checkout(Integer idReservacion, CheckoutForm f) {
        Reservacion r = reservacion(idReservacion);
        exigirEnCurso(r);
        caja.turnoObligatorio();
        MetodoPago metodo = facturacion.metodo(f.getIdMetodo());
        Cuenta cuenta = cuenta(r);
        if (MetodoPago.EFECTIVO.equals(metodo.getNombre())) {
            if (f.getEfectivoRecibido() == null || f.getEfectivoRecibido().compareTo(cuenta.getTotal()) < 0)
                throw new ReglaNegocioException("efectivoRecibido", "El efectivo recibido debe cubrir el total de L " + cuenta.getTotal() + ".");
        }

        Factura factura = facturacion.emitir(r.getCliente(), r, null, Factura.FINAL, cuenta.getLineas(), cuenta.getBaseTurismo());
        facturacion.cobrar(factura, metodo, factura.getTotal(), f.getReferencia());

        EstadoHabitacion sucia = estadoHabitacion(EstadoHabitacion.SUCIA);
        LocalDateTime ahora = LocalDateTime.now();
        for (ReservacionHabitacion rh : r.getHabitaciones()) {
            rh.setCheckoutReal(ahora);
            Habitacion h = rh.getHabitacion();
            h.setEstado(sucia);
            habitaciones.save(h);
            tareas.crearLimpiezaDeSalida(h, r.getCodigo());   // RF-23
        }
        r.setEstado(estadoReservacion(EstadoReservacion.FINALIZADA));
        reservaciones.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "CHECKOUT", "reservacion", r.getId(),
                r.getCodigo() + " · factura " + factura.getNumero() + " · L " + factura.getTotal() + " · " + metodo.getNombre());
        return factura;
    }

    // =================================================================== ayudas

    private void exigirEnCurso(Reservacion r) {
        if (!EstadoReservacion.EN_CURSO.equals(r.getEstado().getNombre()))
            throw new ReglaNegocioException("La reservación " + r.getCodigo() + " está " + r.getEstado().getNombre()
                    + "; esta operación solo se hace con el huésped en el hotel (En curso).");
    }

    private String numeros(Reservacion r) {
        return String.join(", ", r.getHabitaciones().stream().map(x -> x.getHabitacion().getNumero()).toList());
    }

    private EstadoHabitacion estadoHabitacion(String nombre) {
        return estadosHabitacion.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("Falta el estado de habitación " + nombre));
    }

    private EstadoReservacion estadoReservacion(String nombre) {
        return estadosReservacion.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("Falta el estado de reservación " + nombre));
    }
}
