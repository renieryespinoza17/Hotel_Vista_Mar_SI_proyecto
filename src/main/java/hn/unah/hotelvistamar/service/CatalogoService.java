package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.*;
import hn.unah.hotelvistamar.model.*;
import hn.unah.hotelvistamar.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Catálogos que administra el gerente (RF-22, RF-30, RF-32):
 * servicios adicionales, salones, temporadas, políticas de cancelación y CAI.
 * Lo que ya tiene historial no se borra: se desactiva (RNF-11).
 */
@Service
public class CatalogoService {

    private final ServicioRepository servicios;
    private final CategoriaServicioRepository categorias;
    private final SalonRepository salones;
    private final TemporadaRepository temporadas;
    private final PoliticaCancelacionRepository politicas;
    private final CaiRepository cais;
    private final JdbcTemplate jdbc;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public CatalogoService(ServicioRepository servicios, CategoriaServicioRepository categorias, SalonRepository salones,
                           TemporadaRepository temporadas, PoliticaCancelacionRepository politicas, CaiRepository cais,
                           JdbcTemplate jdbc, BitacoraService bitacora, SesionService sesion) {
        this.servicios = servicios;
        this.categorias = categorias;
        this.salones = salones;
        this.temporadas = temporadas;
        this.politicas = politicas;
        this.cais = cais;
        this.jdbc = jdbc;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    private void registrar(String accion, String tabla, Integer id, String detalle) {
        bitacora.registrar(sesion.idUsuarioActual(), accion, tabla, id, detalle);
    }

    // =================================================================== servicios

    public List<Servicio> servicios() { return servicios.listarOrdenados(); }

    public List<CategoriaServicio> categorias() { return categorias.findAll(Sort.by("aplicaA", "nombre")); }

    public Servicio servicio(Integer id) {
        return servicios.findById(id).orElseThrow(() -> new ReglaNegocioException("El servicio no existe."));
    }

    public ServicioForm formServicio(Integer id) {
        ServicioForm f = new ServicioForm();
        if (id == null) return f;
        Servicio s = servicio(id);
        f.setId(s.getId());
        f.setIdCategoria(s.getCategoria().getId());
        f.setNombre(s.getNombre());
        f.setPrecio(s.getPrecio());
        f.setUnidad(s.getUnidad());
        f.setActivo(Boolean.TRUE.equals(s.getActivo()));
        return f;
    }

    @Transactional
    public Servicio guardarServicio(ServicioForm f) {
        boolean nuevo = f.getId() == null;
        String nombre = Textos.limpiar(f.getNombre());
        servicios.findByNombreIgnoreCase(nombre).ifPresent(otro -> {
            if (nuevo || !otro.getId().equals(f.getId()))
                throw new ReglaNegocioException("nombre", "Ya existe el servicio " + otro.getNombre() + ".");
        });
        CategoriaServicio cat = categorias.findById(f.getIdCategoria())
                .orElseThrow(() -> new ReglaNegocioException("idCategoria", "Seleccione una categoría válida."));
        Servicio s = nuevo ? new Servicio() : servicio(f.getId());
        s.setNombre(nombre);
        s.setCategoria(cat);
        s.setPrecio(f.getPrecio());
        s.setUnidad(Textos.limpiar(f.getUnidad()).toLowerCase());
        s.setActivo(f.isActivo());
        s = servicios.save(s);
        registrar(nuevo ? "CREAR" : "MODIFICAR", "servicio", s.getId(), s.getNombre() + ": L " + s.getPrecio() + " " + s.getUnidad());
        return s;
    }

    @Transactional
    public Servicio cambiarActivoServicio(Integer id) {
        Servicio s = servicio(id);
        s.setActivo(!Boolean.TRUE.equals(s.getActivo()));
        servicios.save(s);
        registrar(Boolean.TRUE.equals(s.getActivo()) ? "ACTIVAR" : "DESACTIVAR", "servicio", id, s.getNombre());
        return s;
    }

    // =================================================================== salones

    public List<Salon> salones() { return salones.findAll(Sort.by("nombre")); }

    public Salon salon(Integer id) {
        return salones.findById(id).orElseThrow(() -> new ReglaNegocioException("El salón no existe."));
    }

    public SalonForm formSalon(Integer id) {
        SalonForm f = new SalonForm();
        if (id == null) return f;
        Salon s = salon(id);
        f.setId(s.getId());
        f.setNombre(s.getNombre());
        f.setCapacidad(s.getCapacidad());
        f.setPrecioHora(s.getPrecioHora());
        f.setDescripcion(s.getDescripcion());
        f.setActivo(Boolean.TRUE.equals(s.getActivo()));
        return f;
    }

    @Transactional
    public Salon guardarSalon(SalonForm f) {
        boolean nuevo = f.getId() == null;
        String nombre = Textos.limpiar(f.getNombre());
        salones.findByNombreIgnoreCase(nombre).ifPresent(otro -> {
            if (nuevo || !otro.getId().equals(f.getId()))
                throw new ReglaNegocioException("nombre", "Ya existe el salón " + otro.getNombre() + ".");
        });
        Salon s = nuevo ? new Salon() : salon(f.getId());
        if (!nuevo && !f.isActivo() && Boolean.TRUE.equals(s.getActivo())) validarSalonSinEventos(s);
        s.setNombre(nombre);
        s.setCapacidad(f.getCapacidad());
        s.setPrecioHora(f.getPrecioHora());
        s.setDescripcion(Textos.limpiar(f.getDescripcion()));
        s.setActivo(f.isActivo());
        s = salones.save(s);
        registrar(nuevo ? "CREAR" : "MODIFICAR", "salon", s.getId(), s.getNombre() + ": " + s.getCapacidad() + " personas, L " + s.getPrecioHora() + " por hora");
        return s;
    }

    @Transactional
    public Salon cambiarActivoSalon(Integer id) {
        Salon s = salon(id);
        if (Boolean.TRUE.equals(s.getActivo())) validarSalonSinEventos(s);
        s.setActivo(!Boolean.TRUE.equals(s.getActivo()));
        salones.save(s);
        registrar(Boolean.TRUE.equals(s.getActivo()) ? "ACTIVAR" : "DESACTIVAR", "salon", id, s.getNombre());
        return s;
    }

    private void validarSalonSinEventos(Salon s) {
        Integer n = jdbc.queryForObject("""
                SELECT COUNT(*) FROM reservacion_salon rs JOIN estado_reservacion e ON e.id_estado_res = rs.id_estado_res
                 WHERE rs.id_salon = ? AND rs.fecha_evento >= CURDATE() AND e.nombre IN ('Pendiente', 'Confirmada')""",
                Integer.class, s.getId());
        if (n != null && n > 0)
            throw new ReglaNegocioException("activo", "No se puede retirar el salón " + s.getNombre() + " porque tiene " + n + " evento(s) próximo(s).");
    }

    // =================================================================== temporadas

    public List<Temporada> temporadas() { return temporadas.findAllByOrderByFechaInicioDesc(); }

    public Temporada temporada(Integer id) {
        return temporadas.findById(id).orElseThrow(() -> new ReglaNegocioException("La temporada no existe."));
    }

    public TemporadaForm formTemporada(Integer id) {
        TemporadaForm f = new TemporadaForm();
        if (id == null) return f;
        Temporada t = temporada(id);
        f.setId(t.getId());
        f.setNombre(t.getNombre());
        f.setFechaInicio(t.getFechaInicio());
        f.setFechaFin(t.getFechaFin());
        f.setAjustePorcentaje(t.getAjustePorcentaje());
        return f;
    }

    /** Dos temporadas no pueden cruzarse: cada noche tiene un solo ajuste de precio. */
    @Transactional
    public Temporada guardarTemporada(TemporadaForm f) {
        boolean nueva = f.getId() == null;
        if (f.getFechaFin().isBefore(f.getFechaInicio()))
            throw new ReglaNegocioException("fechaFin", "La fecha de fin no puede ser anterior a la de inicio.");
        if (f.getFechaFin().isAfter(f.getFechaInicio().plusDays(366)))
            throw new ReglaNegocioException("fechaFin", "Una temporada no puede durar más de un año.");
        temporadas.findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(f.getFechaFin(), f.getFechaInicio())
                .stream().filter(o -> nueva || !o.getId().equals(f.getId())).findFirst()
                .ifPresent(o -> {
                    throw new ReglaNegocioException("fechaInicio", "Las fechas se cruzan con la temporada " + o.getNombre()
                            + " (" + o.getFechaInicio() + " al " + o.getFechaFin() + ").");
                });
        Temporada t = nueva ? new Temporada() : temporada(f.getId());
        t.setNombre(Textos.limpiar(f.getNombre()));
        t.setFechaInicio(f.getFechaInicio());
        t.setFechaFin(f.getFechaFin());
        t.setAjustePorcentaje(f.getAjustePorcentaje());
        t = temporadas.save(t);
        registrar(nueva ? "CREAR" : "MODIFICAR", "temporada", t.getId(),
                t.getNombre() + ": " + t.getAjustePorcentaje() + " % del " + t.getFechaInicio() + " al " + t.getFechaFin());
        return t;
    }

    /** Solo se elimina una temporada que no se haya aplicado en ninguna reservación. */
    @Transactional
    public void eliminarTemporada(Integer id) {
        Temporada t = temporada(id);
        Integer usos = jdbc.queryForObject("SELECT COUNT(*) FROM reservacion_habitacion WHERE id_temporada = ?", Integer.class, id);
        if (usos != null && usos > 0)
            throw new ReglaNegocioException("No se puede eliminar la temporada " + t.getNombre() + " porque ya se aplicó en " + usos + " reservación(es).");
        temporadas.delete(t);
        registrar("ELIMINAR", "temporada", id, t.getNombre());
    }

    // =================================================================== políticas de cancelación

    public List<PoliticaCancelacion> politicas() { return politicas.listarOrdenadas(); }

    public PoliticaCancelacion politica(Integer id) {
        return politicas.findById(id).orElseThrow(() -> new ReglaNegocioException("La política no existe."));
    }

    public PoliticaForm formPolitica(Integer id) {
        PoliticaForm f = new PoliticaForm();
        if (id == null) { f.setAplicaA(CategoriaServicio.HABITACION); return f; }
        PoliticaCancelacion p = politica(id);
        f.setId(p.getId());
        f.setAplicaA(p.getAplicaA());
        f.setDiasMinAnticipacion(p.getDiasMinAnticipacion());
        f.setPorcentajeReembolso(p.getPorcentajeReembolso());
        f.setDescripcion(p.getDescripcion());
        f.setActivo(Boolean.TRUE.equals(p.getActivo()));
        return f;
    }

    @Transactional
    public PoliticaCancelacion guardarPolitica(PoliticaForm f) {
        boolean nueva = f.getId() == null;
        politicas.buscarRegla(f.getAplicaA(), f.getDiasMinAnticipacion()).stream()
                .filter(o -> nueva || !o.getId().equals(f.getId())).findFirst()
                .ifPresent(o -> {
                    throw new ReglaNegocioException("diasMinAnticipacion",
                            "Ya existe una regla para " + o.getAplicaA() + " con " + o.getDiasMinAnticipacion() + " días.");
                });
        PoliticaCancelacion p = nueva ? new PoliticaCancelacion() : politica(f.getId());
        p.setAplicaA(f.getAplicaA());
        p.setDiasMinAnticipacion(f.getDiasMinAnticipacion());
        p.setPorcentajeReembolso(f.getPorcentajeReembolso());
        p.setDescripcion(Textos.limpiar(f.getDescripcion()));
        p.setActivo(f.isActivo());
        p = politicas.save(p);
        registrar(nueva ? "CREAR" : "MODIFICAR", "politica_cancelacion", p.getId(),
                p.getAplicaA() + ": " + p.getDiasMinAnticipacion() + " días o más → " + p.getPorcentajeReembolso() + " %");
        return p;
    }

    @Transactional
    public PoliticaCancelacion cambiarActivoPolitica(Integer id) {
        PoliticaCancelacion p = politica(id);
        p.setActivo(!Boolean.TRUE.equals(p.getActivo()));
        politicas.save(p);
        registrar(Boolean.TRUE.equals(p.getActivo()) ? "ACTIVAR" : "DESACTIVAR", "politica_cancelacion", id, p.getDescripcion());
        return p;
    }

    // =================================================================== CAI

    public List<Cai> cais() { return cais.findAllByOrderByFechaLimiteDesc(); }

    public Cai cai(Integer id) {
        return cais.findById(id).orElseThrow(() -> new ReglaNegocioException("El CAI no existe."));
    }

    public CaiForm formCai(Integer id) {
        CaiForm f = new CaiForm();
        if (id == null) { f.setPrefijo("000-001-01-"); f.setCorrelativoInicial(1); return f; }
        Cai c = cai(id);
        f.setId(c.getId());
        f.setNumeroCai(c.getNumeroCai());
        f.setPrefijo(c.getPrefijo());
        f.setCorrelativoInicial(c.getCorrelativoInicial());
        f.setCorrelativoFinal(c.getCorrelativoFinal());
        f.setFechaLimite(c.getFechaLimite());
        f.setActivo(Boolean.TRUE.equals(c.getActivo()));
        return f;
    }

    /**
     * Reglas del CAI: número único, rango válido, fecha límite futura y un solo CAI activo a la vez.
     * Si ya se emitieron facturas con él, el prefijo y el número inicial no se pueden cambiar.
     */
    @Transactional
    public Cai guardarCai(CaiForm f) {
        boolean nuevo = f.getId() == null;
        String numero = f.getNumeroCai().trim().toUpperCase();
        cais.findByNumeroCai(numero).ifPresent(otro -> {
            if (nuevo || !otro.getId().equals(f.getId()))
                throw new ReglaNegocioException("numeroCai", "Ese CAI ya está registrado.");
        });
        if (f.getCorrelativoFinal() < f.getCorrelativoInicial())
            throw new ReglaNegocioException("correlativoFinal", "El número final no puede ser menor que el inicial.");
        if (nuevo && !f.getFechaLimite().isAfter(LocalDate.now()))
            throw new ReglaNegocioException("fechaLimite", "La fecha límite de emisión debe ser posterior a hoy.");

        Cai c = nuevo ? new Cai() : cai(f.getId());
        if (!nuevo) {
            boolean usado = c.getCorrelativoActual() >= c.getCorrelativoInicial();
            if (usado && (!c.getPrefijo().equals(f.getPrefijo()) || !c.getCorrelativoInicial().equals(f.getCorrelativoInicial())))
                throw new ReglaNegocioException("prefijo", "Este CAI ya tiene facturas emitidas: no se puede cambiar el prefijo ni el número inicial.");
            if (f.getCorrelativoFinal() < c.getCorrelativoActual())
                throw new ReglaNegocioException("correlativoFinal", "El número final no puede ser menor que la última factura emitida ("
                        + c.getCorrelativoActual() + ").");
        }
        c.setNumeroCai(numero);
        c.setPrefijo(f.getPrefijo());
        c.setCorrelativoInicial(f.getCorrelativoInicial());
        c.setCorrelativoFinal(f.getCorrelativoFinal());
        if (nuevo) c.setCorrelativoActual(f.getCorrelativoInicial() - 1);   // todavía no hay facturas
        c.setFechaLimite(f.getFechaLimite());
        c.setActivo(f.isActivo());
        c = cais.save(c);
        if (f.isActivo()) desactivarOtrosCai(c.getId());
        registrar(nuevo ? "CREAR" : "MODIFICAR", "cai", c.getId(), "CAI " + c.getNumeroCai() + " · rango " + c.rango());
        return c;
    }

    @Transactional
    public Cai cambiarActivoCai(Integer id) {
        Cai c = cai(id);
        boolean activar = !Boolean.TRUE.equals(c.getActivo());
        if (activar && c.getFechaLimite().isBefore(LocalDate.now()))
            throw new ReglaNegocioException("No se puede activar un CAI vencido (" + c.getFechaLimite() + ").");
        if (activar && c.disponibles() <= 0)
            throw new ReglaNegocioException("No se puede activar un CAI sin números disponibles.");
        c.setActivo(activar);
        cais.save(c);
        if (activar) desactivarOtrosCai(id);
        registrar(activar ? "ACTIVAR" : "DESACTIVAR", "cai", id, "CAI " + c.getNumeroCai());
        return c;
    }

    /** Solo puede haber un CAI en uso: al activar uno, los demás se desactivan. */
    private void desactivarOtrosCai(Integer idActivo) {
        for (Cai otro : cais.findByActivoTrue()) {
            if (!otro.getId().equals(idActivo)) {
                otro.setActivo(false);
                cais.save(otro);
            }
        }
    }
}
