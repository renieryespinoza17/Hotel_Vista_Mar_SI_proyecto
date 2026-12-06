package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.model.*;
import hn.unah.hotelvistamar.repository.CaiRepository;
import hn.unah.hotelvistamar.repository.FacturaRepository;
import hn.unah.hotelvistamar.repository.MetodoPagoRepository;
import hn.unah.hotelvistamar.repository.PagoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Facturación (RF-11, RF-30, RF-34):
 *  - numera cada factura con el siguiente correlativo del CAI vigente (bloqueado para que no se repita);
 *  - no deja facturar si no hay CAI, si venció o si se acabó el rango;
 *  - ISV 15 % sobre el subtotal e impuesto sobre servicios turísticos 4 % sobre el alojamiento;
 *  - las facturas no se borran: el administrador las anula con un motivo.
 */
@Service
public class FacturacionService {

    public static final BigDecimal TASA_ISV = new BigDecimal("0.15");
    public static final BigDecimal TASA_TURISMO = new BigDecimal("0.04");

    private final FacturaRepository facturas;
    private final CaiRepository cais;
    private final PagoRepository pagos;
    private final MetodoPagoRepository metodos;
    private final CajaService caja;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public FacturacionService(FacturaRepository facturas, CaiRepository cais, PagoRepository pagos,
                              MetodoPagoRepository metodos, CajaService caja, BitacoraService bitacora, SesionService sesion) {
        this.facturas = facturas;
        this.cais = cais;
        this.pagos = pagos;
        this.metodos = metodos;
        this.caja = caja;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    public static BigDecimal isv(BigDecimal subtotal) {
        return subtotal.multiply(TASA_ISV).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal turismo(BigDecimal baseAlojamiento) {
        return baseAlojamiento.multiply(TASA_TURISMO).setScale(2, RoundingMode.HALF_UP);
    }

    // =================================================================== consultas

    public Page<Factura> buscar(String q, String estado, LocalDate desde, LocalDate hasta, int pagina) {
        return facturas.buscar(Textos.limpiar(q), estado,
                desde == null ? null : desde.atStartOfDay(),
                hasta == null ? null : hasta.plusDays(1).atStartOfDay(),
                PageRequest.of(Math.max(pagina, 0), 12, Sort.by(Sort.Direction.DESC, "id")));
    }

    public Factura factura(Integer id) {
        return facturas.findById(id).orElseThrow(() -> new ReglaNegocioException("La factura no existe."));
    }

    public List<Pago> pagosDe(Factura f) { return pagos.deFactura(f.getId()); }

    public List<Factura> deReservacion(Integer idReservacion) { return facturas.deReservacion(idReservacion); }

    public MetodoPago metodo(Integer id) {
        return metodos.findById(id).orElseThrow(() -> new ReglaNegocioException("idMetodo", "Seleccione un método de pago válido."));
    }

    // =================================================================== CAI

    /**
     * Elige el CAI con el que se factura: el activo que esté vigente (sin vencer y con números disponibles);
     * si hubiera varios puntos de emisión activos, el que vence primero. Si ninguno sirve, explica por qué.
     */
    static Cai elegirCai(List<Cai> activos) {
        if (activos.isEmpty())
            throw new ReglaNegocioException("No hay un CAI en uso. El administrador debe registrarlo en Administración → CAI.");
        return activos.stream().filter(Cai::isVigente)
                .min(java.util.Comparator.comparing(Cai::getFechaLimite).thenComparing(Cai::getId))
                .orElseThrow(() -> {
                    Cai c = activos.get(0);
                    if (c.getFechaLimite().isBefore(LocalDate.now()))
                        return new ReglaNegocioException("El CAI venció el " + c.getFechaLimite().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                + ". No se pueden emitir facturas hasta registrar uno nuevo.");
                    return new ReglaNegocioException("Se agotó el rango de facturas del CAI. Registre uno nuevo.");
                });
    }

    /** Revisa sin bloquear si se puede facturar, para avisar antes de empezar un cobro. */
    public void validarCaiDisponible() {
        elegirCai(cais.findByActivoTrue());
    }

    /** Toma el siguiente número del CAI dentro de la transacción del cobro (con bloqueo de fila). */
    private Cai siguienteNumero(Factura f) {
        Cai c = elegirCai(cais.activoParaFacturar());
        int siguiente = c.getCorrelativoActual() + 1;
        c.setCorrelativoActual(siguiente);
        cais.save(c);
        f.setCai(c);
        f.setNumero(c.getPrefijo() + String.format("%08d", siguiente));
        return c;
    }

    // =================================================================== emitir

    /**
     * Emite una factura con sus líneas. Debe llamarse dentro de la transacción del proceso que cobra
     * (check-out, anticipo de evento…), para que factura, pago y cambios de estado se guarden juntos (RNF-12).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Factura emitir(Cliente cliente, Reservacion reservacion, ReservacionSalon evento, String tipo,
                          List<FacturaDetalle> lineas, BigDecimal baseTurismo) {
        if (lineas == null || lineas.isEmpty())
            throw new ReglaNegocioException("La factura no tiene líneas.");
        Factura f = new Factura();
        f.setCliente(cliente);
        f.setReservacion(reservacion);
        f.setReservacionSalon(evento);
        f.setTipo(tipo);
        f.setUsuario(sesion.usuarioActual());
        BigDecimal subtotal = lineas.stream().map(FacturaDetalle::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        f.setSubtotal(subtotal);
        f.setIsv(isv(subtotal));
        f.setImpuestoTurismo(turismo(baseTurismo == null ? BigDecimal.ZERO : baseTurismo));
        f.setTotal(f.getSubtotal().add(f.getIsv()).add(f.getImpuestoTurismo()));
        lineas.forEach(f::agregarDetalle);
        siguienteNumero(f);
        Factura guardada = facturas.save(f);
        bitacora.registrar(sesion.idUsuarioActual(), "CREAR", "factura", guardada.getId(),
                "Factura " + guardada.getNumero() + " · " + cliente.getNombreCompleto() + " · L " + guardada.getTotal());
        return guardada;
    }

    /** Registra un cobro en el turno abierto del usuario. Pide referencia si el método la exige. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Pago cobrar(Factura f, MetodoPago metodo, BigDecimal monto, String referencia) {
        String ref = Textos.limpiar(referencia);
        if (Boolean.TRUE.equals(metodo.getRequiereReferencia()) && ref == null)
            throw new ReglaNegocioException("referencia", "Con " + metodo.getNombre() + " hay que anotar el número de voucher o de transferencia.");
        Pago p = new Pago();
        p.setFactura(f);
        p.setMetodo(metodo);
        p.setTurno(caja.turnoObligatorio());
        p.setTipo(Pago.COBRO);
        p.setMonto(monto);
        p.setReferencia(ref);
        return pagos.save(p);
    }

    /** RF-16 · Devuelve dinero al cliente por una cancelación, en el turno abierto del usuario. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Pago reembolsar(Factura f, MetodoPago metodo, BigDecimal monto, String referencia, Cancelacion cancelacion) {
        String ref = Textos.limpiar(referencia);
        if (Boolean.TRUE.equals(metodo.getRequiereReferencia()) && ref == null)
            throw new ReglaNegocioException("referencia", "Con " + metodo.getNombre() + " hay que anotar el número de la transferencia o del voucher.");
        Pago p = new Pago();
        p.setFactura(f);
        p.setMetodo(metodo);
        p.setTurno(caja.turnoObligatorio());
        p.setCancelacion(cancelacion);
        p.setTipo(Pago.REEMBOLSO);
        p.setMonto(monto);
        p.setReferencia(ref);
        return pagos.save(p);
    }

    public List<Factura> deEvento(Integer idEvento) { return facturas.deEvento(idEvento); }

    // =================================================================== anular

    @Transactional
    public Factura anular(Integer id, String motivo) {
        Factura f = factura(id);
        if (f.isAnulada()) throw new ReglaNegocioException("La factura " + f.getNumero() + " ya está anulada.");
        String m = Textos.limpiar(motivo);
        if (m == null || m.length() < 10)
            throw new ReglaNegocioException("Escriba el motivo de la anulación (mínimo 10 caracteres).");
        f.setEstado(Factura.ANULADA);
        facturas.save(f);
        bitacora.registrar(sesion.idUsuarioActual(), "ANULAR", "factura", id, "Factura " + f.getNumero() + " anulada: " + m);
        return f;
    }
}
