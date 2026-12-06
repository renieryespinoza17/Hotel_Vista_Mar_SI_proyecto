package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.TareaForm;
import hn.unah.hotelvistamar.model.*;
import hn.unah.hotelvistamar.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Limpieza y mantenimiento de habitaciones (RF-23, RF-24, RF-25).
 *
 * El estado de la habitación sigue a sus tareas activas:
 *  - una tarea que bloquea (mantenimiento) la saca de venta → Mantenimiento;
 *  - si solo tiene limpieza pendiente queda Sucia, y mientras se limpia queda En limpieza;
 *  - al terminar o cancelar la última tarea vuelve a Disponible;
 *  - una habitación Ocupada no cambia de estado por las tareas: eso lo hace el check-out.
 */
@Service
public class TareaService {

    private final TareaHabitacionRepository tareas;
    private final TipoTareaRepository tipos;
    private final EstadoTareaRepository estadosTarea;
    private final HabitacionRepository habitaciones;
    private final EstadoHabitacionRepository estadosHabitacion;
    private final UsuarioRepository usuarios;
    private final JdbcTemplate jdbc;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public TareaService(TareaHabitacionRepository tareas, TipoTareaRepository tipos, EstadoTareaRepository estadosTarea,
                        HabitacionRepository habitaciones, EstadoHabitacionRepository estadosHabitacion,
                        UsuarioRepository usuarios, JdbcTemplate jdbc, BitacoraService bitacora, SesionService sesion) {
        this.tareas = tareas;
        this.tipos = tipos;
        this.estadosTarea = estadosTarea;
        this.habitaciones = habitaciones;
        this.estadosHabitacion = estadosHabitacion;
        this.usuarios = usuarios;
        this.jdbc = jdbc;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    // =================================================================== consultas

    public List<TareaHabitacion> buscar(Integer idEstado, Integer idTipo, String prioridad, String numero) {
        return tareas.buscar(idEstado, idTipo, Textos.limpiar(prioridad), Textos.limpiar(numero));
    }

    public List<TareaHabitacion> misTareas() { return tareas.activasDe(sesion.idUsuarioActual()); }

    public List<TareaHabitacion> sinAsignar() { return tareas.sinAsignar(); }

    public List<TareaHabitacion> miHistorial() { return tareas.historialDe(sesion.idUsuarioActual()); }

    public TareaHabitacion tarea(Integer id) {
        return tareas.findById(id).orElseThrow(() -> new ReglaNegocioException("La tarea no existe."));
    }

    public List<TipoTarea> tipos() { return tipos.findAll(Sort.by("id")); }

    public List<EstadoTarea> estados() { return estadosTarea.findAll(Sort.by("id")); }

    public List<Habitacion> habitacionesActivas() {
        return habitaciones.findAll(Sort.by("numero")).stream().filter(h -> Boolean.TRUE.equals(h.getActivo())).toList();
    }

    public List<Usuario> personalMantenimiento() { return usuarios.activosDelRol(Rol.MANTENIMIENTO); }

    public boolean esMantenimiento() {
        return Rol.MANTENIMIENTO.equals(sesion.usuarioActual().getRol().getNombre());
    }

    // =================================================================== RF-24 · reportar

    @Transactional
    public TareaHabitacion crear(TareaForm f) {
        Habitacion h = habitaciones.findById(f.getIdHabitacion())
                .orElseThrow(() -> new ReglaNegocioException("idHabitacion", "La habitación no existe."));
        if (!Boolean.TRUE.equals(h.getActivo()))
            throw new ReglaNegocioException("idHabitacion", "La habitación " + h.getNumero() + " está dada de baja.");
        TipoTarea tipo = tipos.findById(f.getIdTipo())
                .orElseThrow(() -> new ReglaNegocioException("idTipo", "Seleccione un tipo de tarea válido."));
        boolean repetida = tareas.activasDeHabitacion(h.getId()).stream().anyMatch(t -> t.getTipo().getId().equals(tipo.getId()));
        if (repetida)
            throw new ReglaNegocioException("idTipo", "La habitación " + h.getNumero() + " ya tiene una tarea de "
                    + tipo.getNombre() + " pendiente o en proceso.");
        Usuario asignado = null;
        if (f.getIdAsignado() != null) asignado = empleadoMantenimiento(f.getIdAsignado());
        else if (esMantenimiento()) asignado = sesion.usuarioActual();

        TareaHabitacion t = new TareaHabitacion();
        t.setHabitacion(h);
        t.setTipo(tipo);
        t.setEstado(estadoTarea(EstadoTarea.PENDIENTE));
        t.setReporta(sesion.usuarioActual());
        t.setAsignado(asignado);
        t.setPrioridad(f.getPrioridad());
        t.setDescripcion(Textos.limpiar(f.getDescripcion()));
        t = tareas.save(t);
        actualizarEstadoHabitacion(h);
        bitacora.registrar(sesion.idUsuarioActual(), "CREAR", "tarea_habitacion", t.getId(),
                "Hab. " + h.getNumero() + " · " + tipo.getNombre() + " · prioridad " + t.getPrioridad() + " · " + t.getDescripcion());
        return t;
    }

    /**
     * RF-23 · Tarea automática de limpieza al hacer el check-out (dentro de la misma transacción).
     * Prioridad Alta si la habitación tiene otra llegada hoy, para tenerla lista a tiempo.
     */
    @Transactional
    public TareaHabitacion crearLimpiezaDeSalida(Habitacion h, String codigoReservacion) {
        TipoTarea tipo = tipos.findByNombre(TipoTarea.LIMPIEZA_SALIDA)
                .orElseThrow(() -> new IllegalStateException("Falta el tipo de tarea " + TipoTarea.LIMPIEZA_SALIDA));
        Integer llegadas = jdbc.queryForObject("""
                SELECT COUNT(*) FROM reservacion_habitacion rh
                  JOIN reservacion r ON r.id_reservacion = rh.id_reservacion
                  JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
                 WHERE rh.id_habitacion = ? AND r.fecha_entrada = CURDATE() AND e.nombre IN ('Pendiente', 'Confirmada')""",
                Integer.class, h.getId());
        TareaHabitacion t = new TareaHabitacion();
        t.setHabitacion(h);
        t.setTipo(tipo);
        t.setEstado(estadoTarea(EstadoTarea.PENDIENTE));
        t.setReporta(sesion.usuarioActual());
        t.setPrioridad(llegadas != null && llegadas > 0 ? TareaHabitacion.ALTA : TareaHabitacion.MEDIA);
        t.setDescripcion("Limpieza después del check-out de " + codigoReservacion
                + (llegadas != null && llegadas > 0 ? " (hay otra llegada hoy)" : ""));
        return tareas.save(t);
    }

    // =================================================================== RF-25 · trabajar la tarea

    /** Un empleado de mantenimiento toma una tarea sin asignar. */
    @Transactional
    public TareaHabitacion tomar(Integer id) {
        TareaHabitacion t = tarea(id);
        if (!esMantenimiento())
            throw new ReglaNegocioException("Solo el personal de mantenimiento toma tareas; use Asignar.");
        if (t.getAsignado() != null)
            throw new ReglaNegocioException("La tarea ya está asignada a " + t.getAsignado().getNombreCompleto() + ".");
        exigirEstado(t, EstadoTarea.PENDIENTE);
        t.setAsignado(sesion.usuarioActual());
        tareas.save(t);
        bitacora.registrar(sesion.idUsuarioActual(), "TOMAR", "tarea_habitacion", id, "Hab. " + t.getHabitacion().getNumero());
        return t;
    }

    @Transactional
    public TareaHabitacion asignar(Integer id, Integer idUsuario) {
        TareaHabitacion t = tarea(id);
        if (!t.isActiva()) throw new ReglaNegocioException("La tarea ya está " + t.getEstado().getNombre() + ".");
        if (idUsuario == null) throw new ReglaNegocioException("Seleccione al empleado de mantenimiento.");
        Usuario u = empleadoMantenimiento(idUsuario);
        t.setAsignado(u);
        tareas.save(t);
        bitacora.registrar(sesion.idUsuarioActual(), "ASIGNAR", "tarea_habitacion", id,
                "Hab. " + t.getHabitacion().getNumero() + " → " + u.getNombreCompleto());
        return t;
    }

    @Transactional
    public TareaHabitacion iniciar(Integer id) {
        TareaHabitacion t = tarea(id);
        exigirResponsable(t);
        exigirEstado(t, EstadoTarea.PENDIENTE);
        if (t.getAsignado() == null) t.setAsignado(sesion.usuarioActual());
        t.setEstado(estadoTarea(EstadoTarea.EN_PROCESO));
        t.setFechaInicio(LocalDateTime.now());
        tareas.save(t);
        actualizarEstadoHabitacion(t.getHabitacion());
        bitacora.registrar(sesion.idUsuarioActual(), "INICIAR", "tarea_habitacion", id,
                "Hab. " + t.getHabitacion().getNumero() + " · " + t.getTipo().getNombre());
        return t;
    }

    /** Termina la tarea con el costo de repuestos; la habitación vuelve a Disponible si ya no tiene otras tareas. */
    @Transactional
    public TareaHabitacion terminar(Integer id, BigDecimal costo) {
        TareaHabitacion t = tarea(id);
        exigirResponsable(t);
        exigirEstado(t, EstadoTarea.EN_PROCESO);
        BigDecimal c = costo == null ? BigDecimal.ZERO : costo;
        if (c.signum() < 0) throw new ReglaNegocioException("El costo de los repuestos no puede ser negativo.");
        if (c.compareTo(new BigDecimal("100000")) > 0) throw new ReglaNegocioException("El costo máximo es L 100,000.00.");
        if (c.scale() > 2) throw new ReglaNegocioException("El costo admite como máximo 2 decimales.");
        t.setCosto(c);
        t.setEstado(estadoTarea(EstadoTarea.TERMINADA));
        t.setFechaFin(LocalDateTime.now());
        tareas.save(t);
        String estado = actualizarEstadoHabitacion(t.getHabitacion());
        bitacora.registrar(sesion.idUsuarioActual(), "TERMINAR", "tarea_habitacion", id,
                "Hab. " + t.getHabitacion().getNumero() + " · " + t.getTipo().getNombre() + " · costo L " + c + " · habitación " + estado);
        return t;
    }

    /** Recepción o administración cancela una tarea reportada por error. */
    @Transactional
    public TareaHabitacion cancelar(Integer id, String motivo) {
        TareaHabitacion t = tarea(id);
        if (esMantenimiento()) throw new ReglaNegocioException("Solo recepción o administración cancelan tareas.");
        if (!t.isActiva()) throw new ReglaNegocioException("La tarea ya está " + t.getEstado().getNombre() + ".");
        String m = Textos.limpiar(motivo);
        if (m == null || m.length() < 5) throw new ReglaNegocioException("Escriba el motivo (mínimo 5 caracteres).");
        t.setEstado(estadoTarea(EstadoTarea.CANCELADA));
        t.setFechaFin(LocalDateTime.now());
        tareas.save(t);
        actualizarEstadoHabitacion(t.getHabitacion());
        bitacora.registrar(sesion.idUsuarioActual(), "CANCELAR", "tarea_habitacion", id,
                "Hab. " + t.getHabitacion().getNumero() + " · " + t.getTipo().getNombre() + " · motivo: " + m);
        return t;
    }

    // =================================================================== estado de la habitación

    /** Recalcula el estado de la habitación según sus tareas activas. Devuelve el estado resultante. */
    private String actualizarEstadoHabitacion(Habitacion h) {
        String actual = h.getEstado().getNombre();
        if (EstadoHabitacion.OCUPADA.equals(actual)) return actual;
        List<TareaHabitacion> activas = tareas.activasDeHabitacion(h.getId());
        String nuevo;
        if (activas.stream().anyMatch(t -> Boolean.TRUE.equals(t.getTipo().getBloqueaHabitacion()))) {
            nuevo = EstadoHabitacion.MANTENIMIENTO;
        } else if (activas.stream().anyMatch(t -> t.getTipo().esLimpieza()
                && EstadoTarea.EN_PROCESO.equals(t.getEstado().getNombre()))) {
            nuevo = EstadoHabitacion.EN_LIMPIEZA;
        } else if (activas.stream().anyMatch(t -> TipoTarea.LIMPIEZA_SALIDA.equals(t.getTipo().getNombre()))
                || (estaSucia(actual) && activas.stream().anyMatch(t -> t.getTipo().esLimpieza()))) {
            nuevo = EstadoHabitacion.SUCIA;
        } else {
            nuevo = EstadoHabitacion.DISPONIBLE;
        }
        if (!nuevo.equals(actual)) {
            h.setEstado(estadosHabitacion.findByNombre(nuevo)
                    .orElseThrow(() -> new IllegalStateException("Falta el estado de habitación " + nuevo)));
            habitaciones.save(h);
        }
        return nuevo;
    }

    // =================================================================== ayudas

    private boolean estaSucia(String estado) {
        return EstadoHabitacion.SUCIA.equals(estado) || EstadoHabitacion.EN_LIMPIEZA.equals(estado);
    }

    /** Mantenimiento solo trabaja sus tareas (o las libres); el administrador puede cerrar cualquiera. */
    private void exigirResponsable(TareaHabitacion t) {
        Usuario yo = sesion.usuarioActual();
        String rol = yo.getRol().getNombre();
        if (Rol.ADMINISTRADOR.equals(rol)) return;
        if (!Rol.MANTENIMIENTO.equals(rol))
            throw new ReglaNegocioException("Las tareas las trabaja el personal de mantenimiento.");
        if (t.getAsignado() != null && !t.getAsignado().getId().equals(yo.getId()))
            throw new ReglaNegocioException("Esta tarea está asignada a " + t.getAsignado().getNombreCompleto() + ".");
    }

    private void exigirEstado(TareaHabitacion t, String estado) {
        if (!estado.equals(t.getEstado().getNombre()))
            throw new ReglaNegocioException("La tarea está " + t.getEstado().getNombre() + "; se esperaba " + estado + ".");
    }

    private Usuario empleadoMantenimiento(Integer id) {
        Usuario u = usuarios.findById(id).orElseThrow(() -> new ReglaNegocioException("idAsignado", "El empleado no existe."));
        if (!Boolean.TRUE.equals(u.getActivo()) || !Rol.MANTENIMIENTO.equals(u.getRol().getNombre()))
            throw new ReglaNegocioException("idAsignado", u.getNombreCompleto() + " no es personal activo de mantenimiento.");
        return u;
    }

    private EstadoTarea estadoTarea(String nombre) {
        return estadosTarea.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("Falta el estado de tarea " + nombre));
    }
}
