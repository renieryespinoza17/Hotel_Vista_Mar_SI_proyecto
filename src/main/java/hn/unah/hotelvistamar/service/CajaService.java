package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.ResumenTurno;
import hn.unah.hotelvistamar.model.MetodoPago;
import hn.unah.hotelvistamar.model.Pago;
import hn.unah.hotelvistamar.model.TurnoCaja;
import hn.unah.hotelvistamar.model.Usuario;
import hn.unah.hotelvistamar.repository.MetodoPagoRepository;
import hn.unah.hotelvistamar.repository.PagoRepository;
import hn.unah.hotelvistamar.repository.TurnoCajaRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/**
 * Turnos de caja (RF-27, RF-28):
 *  - cada recepcionista abre su turno con un fondo inicial y solo puede tener uno abierto;
 *  - todo cobro o reembolso queda en el turno abierto (lo exige también un trigger de la base de datos);
 *  - al cerrar, el procedimiento sp_cerrar_turno calcula el efectivo esperado dentro de una transacción.
 */
@Service
public class CajaService {

    private final TurnoCajaRepository turnos;
    private final PagoRepository pagos;
    private final MetodoPagoRepository metodos;
    private final JdbcTemplate jdbc;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public CajaService(TurnoCajaRepository turnos, PagoRepository pagos, MetodoPagoRepository metodos,
                       JdbcTemplate jdbc, BitacoraService bitacora, SesionService sesion) {
        this.turnos = turnos;
        this.pagos = pagos;
        this.metodos = metodos;
        this.jdbc = jdbc;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    public Optional<TurnoCaja> turnoAbiertoActual() {
        return turnos.abiertoDe(sesion.idUsuarioActual());
    }

    /** Para cobrar: si el usuario no tiene turno abierto, no se puede (RF-27). */
    public TurnoCaja turnoObligatorio() {
        return turnoAbiertoActual().orElseThrow(() -> new ReglaNegocioException(
                "Para cobrar primero abra su turno de caja (menú Caja)."));
    }

    public TurnoCaja turno(Integer id) {
        return turnos.findById(id).orElseThrow(() -> new ReglaNegocioException("El turno no existe."));
    }

    public List<TurnoCaja> turnosRecientes() { return turnos.todosRecientes(); }

    public List<TurnoCaja> misTurnos() { return turnos.deUsuario(sesion.idUsuarioActual()); }

    public List<Pago> pagosDe(TurnoCaja t) { return pagos.deTurno(t.getId()); }

    public List<MetodoPago> metodos() { return metodos.findAll(); }

    @Transactional
    public TurnoCaja abrir(BigDecimal montoInicial) {
        Usuario u = sesion.usuarioActual();
        turnos.abiertoDe(u.getId()).ifPresent(t -> {
            throw new ReglaNegocioException("Ya tiene un turno abierto desde el " + t.getFechaApertura().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + ". Ciérrelo antes de abrir otro.");
        });
        TurnoCaja t = new TurnoCaja();
        t.setUsuario(u);
        t.setMontoInicial(montoInicial);
        t = turnos.save(t);
        bitacora.registrar(u.getId(), "ABRIR_CAJA", "turno_caja", t.getId(), "Fondo inicial L " + montoInicial);
        return t;
    }

    /** Totales del turno por método de pago. */
    public List<ResumenTurno> resumen(TurnoCaja t) {
        Map<String, BigDecimal[]> m = new LinkedHashMap<>();
        Map<String, int[]> n = new LinkedHashMap<>();
        for (MetodoPago mp : metodos.findAll()) {
            m.put(mp.getNombre(), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            n.put(mp.getNombre(), new int[]{0, 0});
        }
        for (Pago p : pagosDe(t)) {
            String k = p.getMetodo().getNombre();
            int i = Pago.COBRO.equals(p.getTipo()) ? 0 : 1;
            m.get(k)[i] = m.get(k)[i].add(p.getMonto());
            n.get(k)[i]++;
        }
        List<ResumenTurno> r = new ArrayList<>();
        m.forEach((k, v) -> r.add(new ResumenTurno(k, n.get(k)[0], n.get(k)[1], v[0], v[1])));
        return r;
    }

    /** Fondo inicial + cobros en efectivo − reembolsos en efectivo (la misma fórmula del procedimiento). */
    public BigDecimal efectivoEsperado(TurnoCaja t) {
        BigDecimal e = t.getMontoInicial();
        for (Pago p : pagosDe(t)) {
            if (MetodoPago.EFECTIVO.equals(p.getMetodo().getNombre())) {
                e = Pago.COBRO.equals(p.getTipo()) ? e.add(p.getMonto()) : e.subtract(p.getMonto());
            }
        }
        return e;
    }

    /**
     * Cierra el turno con el procedimiento almacenado sp_cerrar_turno (transacción en la base de datos).
     * No lleva @Transactional a propósito: el procedimiento abre y confirma su propia transacción.
     * Si hay diferencia entre lo contado y lo esperado, la justificación es obligatoria.
     */
    public TurnoCaja cerrar(BigDecimal contado, String observaciones) {
        TurnoCaja t = turnoObligatorioParaCerrar();
        BigDecimal esperado = efectivoEsperado(t);
        String obs = Textos.limpiar(observaciones);
        if (contado.compareTo(esperado) != 0 && (obs == null || obs.length() < 5))
            throw new ReglaNegocioException("observaciones", "Hay una diferencia de L " + contado.subtract(esperado)
                    + ". Escriba la justificación (mínimo 5 caracteres).");
        jdbc.update("CALL sp_cerrar_turno(?, ?, ?)", t.getId(), contado, obs);
        bitacora.registrar(sesion.idUsuarioActual(), "CIERRE_CAJA", "turno_caja", t.getId(),
                "Esperado L " + esperado + " · contado L " + contado + " · diferencia L " + contado.subtract(esperado));
        return turno(t.getId());
    }

    private TurnoCaja turnoObligatorioParaCerrar() {
        return turnoAbiertoActual().orElseThrow(() -> new ReglaNegocioException("No tiene un turno de caja abierto."));
    }
}
