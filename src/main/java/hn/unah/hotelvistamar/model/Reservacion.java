package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** Encabezado de la reservación de hospedaje: quién, cuándo y por qué canal (RF-06). */
@Entity
@Table(name = "reservacion")
public class Reservacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reservacion")
    private Integer id;

    @Column(name = "codigo", nullable = false, length = 12)
    private String codigo;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_canal", nullable = false)
    private CanalReserva canal;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_estado_res", nullable = false)
    private EstadoReservacion estado;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_entrada", nullable = false)
    private LocalDate fechaEntrada;

    @Column(name = "fecha_salida", nullable = false)
    private LocalDate fechaSalida;

    @Column(name = "num_adultos", nullable = false)
    private Integer numAdultos;

    @Column(name = "num_ninos", nullable = false)
    private Integer numNinos = 0;

    @Column(name = "observaciones", length = 255)
    private String observaciones;

    @Column(name = "fecha_registro", insertable = false, updatable = false)
    private LocalDateTime fechaRegistro;

    /** Detalle: habitaciones incluidas. Se guardan junto con el encabezado en una sola transacción (RNF-12). */
    @OneToMany(mappedBy = "reservacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id")
    private List<ReservacionHabitacion> habitaciones = new ArrayList<>();

    public void agregarHabitacion(ReservacionHabitacion rh) {
        rh.setReservacion(this);
        habitaciones.add(rh);
    }

    public long getNoches() {
        return ChronoUnit.DAYS.between(fechaEntrada, fechaSalida);
    }

    public int getHuespedes() {
        return numAdultos + (numNinos == null ? 0 : numNinos);
    }

    public BigDecimal getTotalAlojamiento() {
        return habitaciones.stream().map(ReservacionHabitacion::getSubtotalAlojamiento)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public boolean esCancelable() {
        String e = estado.getNombre();
        return EstadoReservacion.PENDIENTE.equals(e) || EstadoReservacion.CONFIRMADA.equals(e);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public CanalReserva getCanal() { return canal; }
    public void setCanal(CanalReserva canal) { this.canal = canal; }
    public EstadoReservacion getEstado() { return estado; }
    public void setEstado(EstadoReservacion estado) { this.estado = estado; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDate getFechaEntrada() { return fechaEntrada; }
    public void setFechaEntrada(LocalDate fechaEntrada) { this.fechaEntrada = fechaEntrada; }
    public LocalDate getFechaSalida() { return fechaSalida; }
    public void setFechaSalida(LocalDate fechaSalida) { this.fechaSalida = fechaSalida; }
    public Integer getNumAdultos() { return numAdultos; }
    public void setNumAdultos(Integer numAdultos) { this.numAdultos = numAdultos; }
    public Integer getNumNinos() { return numNinos; }
    public void setNumNinos(Integer numNinos) { this.numNinos = numNinos; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public List<ReservacionHabitacion> getHabitaciones() { return habitaciones; }
}
