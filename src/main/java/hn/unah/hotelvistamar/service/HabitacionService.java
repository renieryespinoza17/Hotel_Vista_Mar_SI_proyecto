package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.HabitacionForm;
import hn.unah.hotelvistamar.dto.TipoHabitacionForm;
import hn.unah.hotelvistamar.model.EstadoHabitacion;
import hn.unah.hotelvistamar.model.Habitacion;
import hn.unah.hotelvistamar.model.TipoHabitacion;
import hn.unah.hotelvistamar.repository.EstadoHabitacionRepository;
import hn.unah.hotelvistamar.repository.HabitacionRepository;
import hn.unah.hotelvistamar.repository.TipoHabitacionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Habitaciones y tipos de habitación (RF-03). */
@Service
public class HabitacionService {

    private final HabitacionRepository habitaciones;
    private final TipoHabitacionRepository tipos;
    private final EstadoHabitacionRepository estados;
    private final JdbcTemplate jdbc;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public HabitacionService(HabitacionRepository habitaciones, TipoHabitacionRepository tipos,
                             EstadoHabitacionRepository estados, JdbcTemplate jdbc,
                             BitacoraService bitacora, SesionService sesion) {
        this.habitaciones = habitaciones;
        this.tipos = tipos;
        this.estados = estados;
        this.jdbc = jdbc;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    // ------------------------------------------------------------------ habitaciones

    public List<Habitacion> buscar(Integer idTipo, Integer idEstado, Boolean activo) {
        return habitaciones.buscar(idTipo, idEstado, activo);
    }

    public Habitacion buscarPorId(Integer id) {
        return habitaciones.findById(id).orElseThrow(() -> new ReglaNegocioException("La habitación no existe."));
    }

    public List<EstadoHabitacion> estados() {
        return estados.findAll(Sort.by("id"));
    }

    public HabitacionForm aFormulario(Habitacion h) {
        HabitacionForm f = new HabitacionForm();
        f.setId(h.getId());
        f.setNumero(h.getNumero());
        f.setPiso(h.getPiso());
        f.setIdTipo(h.getTipo().getId());
        f.setIdEstado(h.getEstado().getId());
        f.setObservaciones(h.getObservaciones());
        f.setActivo(Boolean.TRUE.equals(h.getActivo()));
        return f;
    }

    @Transactional
    public Habitacion guardar(HabitacionForm f) {
        boolean nueva = f.getId() == null;
        String numero = f.getNumero().trim().toUpperCase();
        habitaciones.findByNumero(numero).ifPresent(otra -> {
            if (nueva || !otra.getId().equals(f.getId()))
                throw new ReglaNegocioException("numero", "Ya existe la habitación " + numero + ".");
        });
        TipoHabitacion tipo = tipos.findById(f.getIdTipo())
                .orElseThrow(() -> new ReglaNegocioException("idTipo", "Seleccione un tipo válido."));
        EstadoHabitacion estado = estados.findById(f.getIdEstado())
                .orElseThrow(() -> new ReglaNegocioException("idEstado", "Seleccione un estado válido."));

        Habitacion h = nueva ? new Habitacion() : buscarPorId(f.getId());
        String estadoAnterior = nueva ? null : h.getEstado().getNombre();
        boolean pasaAOcupada = EstadoHabitacion.OCUPADA.equals(estado.getNombre()) && !EstadoHabitacion.OCUPADA.equals(estadoAnterior);
        boolean dejaOcupada = EstadoHabitacion.OCUPADA.equals(estadoAnterior) && !EstadoHabitacion.OCUPADA.equals(estado.getNombre());
        if (pasaAOcupada)
            throw new ReglaNegocioException("idEstado", "Una habitación solo pasa a Ocupada al registrar el check-in.");
        if (dejaOcupada)
            throw new ReglaNegocioException("idEstado", "Una habitación ocupada solo se libera al registrar el check-out.");
        if (!nueva && !f.isActivo() && Boolean.TRUE.equals(h.getActivo()))
            validarPuedeDesactivar(h);

        h.setNumero(numero);
        h.setPiso(f.getPiso());
        h.setTipo(tipo);
        h.setEstado(estado);
        h.setObservaciones(Textos.limpiar(f.getObservaciones()));
        h.setActivo(f.isActivo());
        h = habitaciones.save(h);
        bitacora.registrar(sesion.idUsuarioActual(), nueva ? "CREAR" : "MODIFICAR", "habitacion", h.getId(),
                "Habitación " + h.getNumero() + " · " + tipo.getNombre() + " · " + estado.getNombre());
        return h;
    }

    /** Activa o retira una habitación de la venta sin borrar su historial (RNF-11). */
    @Transactional
    public Habitacion cambiarActivo(Integer id) {
        Habitacion h = buscarPorId(id);
        if (Boolean.TRUE.equals(h.getActivo())) validarPuedeDesactivar(h);
        h.setActivo(!Boolean.TRUE.equals(h.getActivo()));
        habitaciones.save(h);
        bitacora.registrar(sesion.idUsuarioActual(), Boolean.TRUE.equals(h.getActivo()) ? "ACTIVAR" : "DESACTIVAR",
                "habitacion", h.getId(), "Habitación " + h.getNumero());
        return h;
    }

    private void validarPuedeDesactivar(Habitacion h) {
        if (EstadoHabitacion.OCUPADA.equals(h.getEstado().getNombre()))
            throw new ReglaNegocioException("activo", "No se puede desactivar la habitación " + h.getNumero() + " porque está ocupada.");
        Integer futuras = jdbc.queryForObject("""
                SELECT COUNT(*) FROM reservacion_habitacion rh
                  JOIN reservacion r ON r.id_reservacion = rh.id_reservacion
                  JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
                 WHERE rh.id_habitacion = ? AND r.fecha_salida >= CURDATE()
                   AND e.nombre IN ('Pendiente', 'Confirmada', 'En curso')""", Integer.class, h.getId());
        if (futuras != null && futuras > 0)
            throw new ReglaNegocioException("activo", "No se puede desactivar la habitación " + h.getNumero()
                    + " porque tiene " + futuras + " reservación(es) pendiente(s).");
    }

    // ------------------------------------------------------------------ tipos de habitación

    public List<TipoHabitacion> tipos() {
        return tipos.findAll(Sort.by("precioBase"));
    }

    public TipoHabitacion buscarTipo(Integer id) {
        return tipos.findById(id).orElseThrow(() -> new ReglaNegocioException("El tipo de habitación no existe."));
    }

    public long habitacionesDelTipo(Integer idTipo) {
        return habitaciones.countByTipo_Id(idTipo);
    }

    public TipoHabitacionForm aFormulario(TipoHabitacion t) {
        TipoHabitacionForm f = new TipoHabitacionForm();
        f.setId(t.getId());
        f.setNombre(t.getNombre());
        f.setDescripcion(t.getDescripcion());
        f.setCapacidadMax(t.getCapacidadMax());
        f.setPrecioBase(t.getPrecioBase());
        f.setRecargoCheckin(t.getRecargoCheckin());
        return f;
    }

    @Transactional
    public TipoHabitacion guardarTipo(TipoHabitacionForm f) {
        boolean nuevo = f.getId() == null;
        String nombre = Textos.limpiar(f.getNombre());
        tipos.findByNombreIgnoreCase(nombre).ifPresent(otro -> {
            if (nuevo || !otro.getId().equals(f.getId()))
                throw new ReglaNegocioException("nombre", "Ya existe el tipo de habitación " + otro.getNombre() + ".");
        });
        TipoHabitacion t = nuevo ? new TipoHabitacion() : buscarTipo(f.getId());
        t.setNombre(nombre);
        t.setDescripcion(Textos.limpiar(f.getDescripcion()));
        t.setCapacidadMax(f.getCapacidadMax());
        t.setPrecioBase(f.getPrecioBase());
        t.setRecargoCheckin(f.getRecargoCheckin());
        t = tipos.save(t);
        bitacora.registrar(sesion.idUsuarioActual(), nuevo ? "CREAR" : "MODIFICAR", "tipo_habitacion", t.getId(),
                "Tipo " + t.getNombre() + ": L " + t.getPrecioBase() + " por noche");
        return t;
    }

    @Transactional
    public void eliminarTipo(Integer id) {
        TipoHabitacion t = buscarTipo(id);
        long n = habitaciones.countByTipo_Id(id);
        if (n > 0)
            throw new ReglaNegocioException("No se puede eliminar el tipo " + t.getNombre() + " porque tiene " + n + " habitación(es).");
        tipos.delete(t);
        bitacora.registrar(sesion.idUsuarioActual(), "ELIMINAR", "tipo_habitacion", id, "Tipo eliminado: " + t.getNombre());
    }
}
