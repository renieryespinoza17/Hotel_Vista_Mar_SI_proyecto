package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.Cotizacion;
import hn.unah.hotelvistamar.dto.ReservaForm;
import hn.unah.hotelvistamar.dto.VistaCancelacion;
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
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Reservaciones de habitaciones:
 *  RF-05 disponibilidad por fechas · RF-06 registro con una o varias habitaciones · RF-07 sin dobles reservas
 *  RF-31 cancelación con política · RF-32 ajuste de temporada por noche · RNF-12 todo en una transacción.
 */
@Service
public class ReservacionService {

    public static final int MAX_NOCHES = 60;
    private static final BigDecimal CIEN = new BigDecimal("100");

    private final ReservacionRepository reservaciones;
    private final HabitacionRepository habitaciones;
    private final TipoHabitacionRepository tipos;
    private final ClienteRepository clientes;
    private final CanalReservaRepository canales;
    private final EstadoReservacionRepository estados;
    private final TemporadaRepository temporadas;
    private final PoliticaCancelacionRepository politicas;
    private final CancelacionRepository cancelaciones;
    private final JdbcTemplate jdbc;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public ReservacionService(ReservacionRepository reservaciones, HabitacionRepository habitaciones,
                              TipoHabitacionRepository tipos, ClienteRepository clientes, CanalReservaRepository canales,
                              EstadoReservacionRepository estados, TemporadaRepository temporadas,
                              PoliticaCancelacionRepository politicas, CancelacionRepository cancelaciones,
                              JdbcTemplate jdbc, BitacoraService bitacora, SesionService sesion) {
        this.reservaciones = reservaciones;
        this.habitaciones = habitaciones;
        this.tipos = tipos;
        this.clientes = clientes;
        this.canales = canales;
        this.estados = estados;
        this.temporadas = temporadas;
        this.politicas = politicas;
        this.cancelaciones = cancelaciones;
        this.jdbc = jdbc;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    // =================================================================== listas para las vistas

    public Page<Reservacion> buscar(String q, Integer idEstado, LocalDate desde, LocalDate hasta, int pagina) {
        return reservaciones.buscar(Textos.limpiar(q), idEstado, desde, hasta,
                PageRequest.of(Math.max(pagina, 0), 12, Sort.by(Sort.Direction.DESC, "fechaEntrada", "id")));
    }

    public Reservacion buscarPorId(Integer id) {
        return reservaciones.findById(id).orElseThrow(() -> new ReglaNegocioException("La reservación no existe."));
    }

    public Optional<Cancelacion> cancelacionDe(Integer idReservacion) {
        return cancelaciones.findByReservacion_Id(idReservacion);
    }

    public List<TipoHabitacion> tipos() { return tipos.findAll(Sort.by("precioBase")); }

    public List<Cliente> clientes() { return clientes.findAll(Sort.by("apellido", "nombre")); }

    public List<CanalReserva> canales() { return canales.findAll(Sort.by("id")); }

    public List<EstadoReservacion> estados() { return estados.findAll(Sort.by("id")); }

    // =================================================================== RF-05 · disponibilidad

    /** Valida el rango de fechas de una búsqueda o reservación nueva. */
    public void validarFechas(LocalDate entrada, LocalDate salida) {
        if (entrada == null || salida == null)
            throw new ReglaNegocioException("fechaEntrada", "Indique la fecha de entrada y la de salida.");
        if (entrada.isBefore(LocalDate.now()))
            throw new ReglaNegocioException("fechaEntrada", "La fecha de entrada no puede ser anterior a hoy.");
        if (!salida.isAfter(entrada))
            throw new ReglaNegocioException("fechaSalida", "La fecha de salida debe ser posterior a la de entrada.");
        if (ChronoUnit.DAYS.between(entrada, salida) > MAX_NOCHES)
            throw new ReglaNegocioException("fechaSalida", "Una reservación no puede pasar de " + MAX_NOCHES + " noches.");
        if (entrada.isAfter(LocalDate.now().plusYears(2)))
            throw new ReglaNegocioException("fechaEntrada", "Solo se reciben reservaciones con hasta 2 años de anticipación.");
    }

    /** Ids de las habitaciones que ya tienen una reservación activa que se cruza con el rango. */
    private Set<Integer> ocupadas(LocalDate entrada, LocalDate salida) {
        return new HashSet<>(jdbc.queryForList("""
                SELECT DISTINCT rh.id_habitacion
                  FROM reservacion_habitacion rh
                  JOIN reservacion r ON r.id_reservacion = rh.id_reservacion
                  JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
                 WHERE e.nombre NOT IN ('Cancelada', 'No se presentó')
                   AND r.fecha_entrada < ? AND r.fecha_salida > ?""", Integer.class, salida, entrada));
    }

    /**
     * Habitaciones libres para el rango. Si la llegada es hoy, se excluyen las que están en mantenimiento
     * u ocupadas físicamente; para fechas futuras se muestran todas las activas sin reservación.
     */
    public List<Habitacion> disponibles(LocalDate entrada, LocalDate salida, Integer idTipo) {
        validarFechas(entrada, salida);
        Set<Integer> ocupadas = ocupadas(entrada, salida);
        boolean llegaHoy = entrada.equals(LocalDate.now());
        return habitaciones.buscar(idTipo, null, true).stream()
                .filter(h -> !ocupadas.contains(h.getId()))
                .filter(h -> !llegaHoy || !(EstadoHabitacion.MANTENIMIENTO.equals(h.getEstado().getNombre())
                        || EstadoHabitacion.OCUPADA.equals(h.getEstado().getNombre())))
                .collect(Collectors.toList());
    }

    // =================================================================== RF-32 · precio con temporada

    public Map<Integer, Cotizacion> cotizar(List<Habitacion> lista, LocalDate entrada, LocalDate salida) {
        List<Temporada> enRango = temporadas.findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(salida.minusDays(1), entrada);
        Map<Integer, Cotizacion> r = new LinkedHashMap<>();
        for (Habitacion h : lista) r.put(h.getId(), cotizar(h, entrada, salida, enRango));
        return r;
    }

    /** Suma noche por noche: cada noche usa el ajuste de la temporada en la que cae. */
    private Cotizacion cotizar(Habitacion h, LocalDate entrada, LocalDate salida, List<Temporada> enRango) {
        BigDecimal base = h.getTipo().getPrecioBase();
        BigDecimal subtotal = BigDecimal.ZERO;
        Map<Temporada, Long> usadas = new LinkedHashMap<>();
        long noches = ChronoUnit.DAYS.between(entrada, salida);
        for (LocalDate noche = entrada; noche.isBefore(salida); noche = noche.plusDays(1)) {
            final LocalDate n = noche;
            Temporada t = enRango.stream().filter(x -> x.incluye(n)).findFirst().orElse(null);
            BigDecimal precio = base;
            if (t != null) {
                precio = base.multiply(CIEN.add(t.getAjustePorcentaje())).divide(CIEN, 2, RoundingMode.HALF_UP);
                usadas.merge(t, 1L, Long::sum);
            }
            subtotal = subtotal.add(precio);
        }
        BigDecimal promedio = subtotal.divide(BigDecimal.valueOf(noches), 2, RoundingMode.HALF_UP);
        Temporada principal = usadas.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        long nochesTemporada = usadas.values().stream().mapToLong(Long::longValue).sum();
        return new Cotizacion(h, noches, promedio, subtotal.setScale(2, RoundingMode.HALF_UP), principal, nochesTemporada);
    }

    // =================================================================== RF-06 · registrar

    @Transactional
    public Reservacion crear(ReservaForm f) {
        validarFechas(f.getFechaEntrada(), f.getFechaSalida());
        Cliente cliente = clientes.findById(f.getIdCliente())
                .orElseThrow(() -> new ReglaNegocioException("idCliente", "Seleccione un cliente válido."));
        CanalReserva canal = canales.findById(f.getIdCanal())
                .orElseThrow(() -> new ReglaNegocioException("idCanal", "Seleccione un canal válido."));

        List<Integer> ids = f.getHabitaciones().stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) throw new ReglaNegocioException("habitaciones", "Seleccione al menos una habitación.");
        List<Habitacion> elegidas = habitaciones.findAllById(ids);
        if (elegidas.size() != ids.size()) throw new ReglaNegocioException("habitaciones", "Alguna habitación seleccionada ya no existe.");

        // RF-07: ninguna de las habitaciones puede estar reservada en esas fechas
        Set<Integer> libres = disponibles(f.getFechaEntrada(), f.getFechaSalida(), null).stream()
                .map(Habitacion::getId).collect(Collectors.toSet());
        String noLibres = elegidas.stream().filter(h -> !libres.contains(h.getId())).map(Habitacion::getNumero)
                .collect(Collectors.joining(", "));
        if (!noLibres.isEmpty())
            throw new ReglaNegocioException("habitaciones", "Ya no están disponibles en esas fechas: " + noLibres + ". Vuelva a buscar.");

        // La capacidad de las habitaciones debe alcanzar para todos los huéspedes
        int capacidad = elegidas.stream().mapToInt(h -> h.getTipo().getCapacidadMax()).sum();
        if (f.getHuespedes() > capacidad)
            throw new ReglaNegocioException("habitaciones", "Las habitaciones elegidas son para " + capacidad
                    + " personas y la reservación es de " + f.getHuespedes() + ". Agregue otra habitación.");

        String estadoInicial = f.isConfirmada() ? EstadoReservacion.CONFIRMADA : EstadoReservacion.PENDIENTE;
        Reservacion r = new Reservacion();
        r.setCodigo(siguienteCodigo());
        r.setCliente(cliente);
        r.setCanal(canal);
        r.setEstado(estado(estadoInicial));
        r.setUsuario(sesion.usuarioActual());
        r.setFechaEntrada(f.getFechaEntrada());
        r.setFechaSalida(f.getFechaSalida());
        r.setNumAdultos(f.getNumAdultos());
        r.setNumNinos(f.getNumNinos());
        r.setObservaciones(Textos.limpiar(f.getObservaciones()));

        Map<Integer, Cotizacion> precios = cotizar(elegidas, f.getFechaEntrada(), f.getFechaSalida());
        elegidas.stream().sorted(Comparator.comparing(Habitacion::getNumero)).forEach(h -> {
            Cotizacion c = precios.get(h.getId());
            ReservacionHabitacion rh = new ReservacionHabitacion();
            rh.setHabitacion(h);
            rh.setTemporada(c.getTemporada());
            rh.setPrecioNoche(c.getPrecioNoche());
            rh.setSubtotalAlojamiento(c.getSubtotal());
            rh.setRecargoCheckin(BigDecimal.ZERO);
            r.agregarHabitacion(rh);
        });
        Reservacion guardada = reservaciones.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "CREAR", "reservacion", guardada.getId(),
                guardada.getCodigo() + " · " + cliente.getNombreCompleto() + " · " + guardada.getHabitaciones().size()
                        + " hab. · L " + guardada.getTotalAlojamiento());
        return guardada;
    }

    /** Código para el cliente: RV-2026-0001, consecutivo por año. */
    private String siguienteCodigo() {
        String prefijo = "RV-" + LocalDate.now().getYear() + "-";
        Integer ultimo = jdbc.queryForObject(
                "SELECT COALESCE(MAX(CAST(SUBSTRING(codigo, 9) AS UNSIGNED)), 0) FROM reservacion WHERE codigo LIKE ?",
                Integer.class, prefijo + "%");
        return prefijo + String.format("%04d", (ultimo == null ? 0 : ultimo) + 1);
    }

    private EstadoReservacion estado(String nombre) {
        return estados.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("Falta el estado de reservación " + nombre + " en la base de datos"));
    }

    // =================================================================== confirmar

    @Transactional
    public Reservacion confirmar(Integer id) {
        Reservacion r = buscarPorId(id);
        if (!EstadoReservacion.PENDIENTE.equals(r.getEstado().getNombre()))
            throw new ReglaNegocioException("Solo se confirman reservaciones en estado Pendiente.");
        r.setEstado(estado(EstadoReservacion.CONFIRMADA));
        reservaciones.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "MODIFICAR", "reservacion", id, r.getCodigo() + " confirmada");
        return r;
    }

    // =================================================================== RF-31 · cancelar

    /** Calcula sin guardar nada qué política aplica y cuánto se devolvería si se cancela hoy. */
    public VistaCancelacion vistaCancelacion(Reservacion r) {
        long dias = Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), r.getFechaEntrada()));
        PoliticaCancelacion politica = politicas.activasDe(CategoriaServicio.HABITACION).stream()
                .filter(p -> dias >= p.getDiasMinAnticipacion()).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("No hay una política de cancelación activa para habitaciones. "
                        + "Regístrela en Administración → Políticas de cancelación."));
        BigDecimal pagado = montoPagado(r.getId());
        BigDecimal reembolso = pagado.multiply(politica.getPorcentajeReembolso()).divide(CIEN, 2, RoundingMode.HALF_UP);
        return new VistaCancelacion(dias, politica, pagado, reembolso, pagado.subtract(reembolso));
    }

    /** Cobros menos reembolsos de las facturas vigentes de la reservación. */
    private BigDecimal montoPagado(Integer idReservacion) {
        BigDecimal m = jdbc.queryForObject("""
                SELECT COALESCE(SUM(CASE WHEN p.tipo = 'Cobro' THEN p.monto ELSE -p.monto END), 0)
                  FROM pago p JOIN factura f ON f.id_factura = p.id_factura
                 WHERE f.id_reservacion = ? AND f.estado = 'Emitida'""", BigDecimal.class, idReservacion);
        return m == null ? BigDecimal.ZERO : m.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional
    public Cancelacion cancelar(Integer id, String motivo) {
        Reservacion r = buscarPorId(id);
        if (!r.esCancelable())
            throw new ReglaNegocioException("La reservación " + r.getCodigo() + " está " + r.getEstado().getNombre()
                    + " y ya no se puede cancelar.");
        String m = Textos.limpiar(motivo);
        if (m == null || m.length() < 5)
            throw new ReglaNegocioException("Escriba el motivo de la cancelación (mínimo 5 caracteres).");
        if (m.length() > 200) m = m.substring(0, 200);

        VistaCancelacion v = vistaCancelacion(r);
        Cancelacion c = new Cancelacion();
        c.setReservacion(r);
        c.setPolitica(v.getPolitica());
        c.setUsuario(sesion.usuarioActual());
        c.setMotivo(m);
        c.setMontoPagado(v.getMontoPagado());
        c.setMontoReembolso(v.getReembolso());
        c.setMontoRetenido(v.getRetenido());
        cancelaciones.save(c);

        r.setEstado(estado(EstadoReservacion.CANCELADA));
        reservaciones.save(r);
        bitacora.registrar(sesion.idUsuarioActual(), "CANCELAR", "reservacion", id,
                r.getCodigo() + " cancelada · reembolso L " + v.getReembolso() + " · motivo: " + m);
        return c;
    }
}
