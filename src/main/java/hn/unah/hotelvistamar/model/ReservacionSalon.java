package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Reservación de un salón para un evento (RF-14). Precio por hora y anticipo quedan guardados como histórico. */
@Entity
@Table(name = "reservacion_salon")
public class ReservacionSalon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_res_salon")
    private Integer id;

    @Column(name = "codigo", nullable = false, length = 12)
    private String codigo;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_salon", nullable = false)
    private Salon salon;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_tipo_evento", nullable = false)
    private TipoEvento tipoEvento;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_estado_res", nullable = false)
    private EstadoReservacion estado;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_evento", nullable = false)
    private LocalDate fechaEvento;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Column(name = "num_invitados", nullable = false)
    private Integer numInvitados;

    @Column(name = "precio_hora", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioHora;

    @Column(name = "subtotal_salon", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotalSalon;

    @Column(name = "anticipo_requerido", nullable = false, precision = 10, scale = 2)
    private BigDecimal anticipoRequerido;

    @Column(name = "observaciones", length = 255)
    private String observaciones;

    @Column(name = "fecha_registro", insertable = false, updatable = false)
    private LocalDateTime fechaRegistro;

    @OneToMany(mappedBy = "reservacionSalon", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("id")
    private List<ReservacionSalonServicio> servicios = new ArrayList<>();

    public void agregarServicio(ReservacionSalonServicio s) {
        s.setReservacionSalon(this);
        servicios.add(s);
    }

    /** Duración del evento en horas (admite medias horas). */
    public BigDecimal getHoras() {
        return BigDecimal.valueOf(Duration.between(horaInicio, horaFin).toMinutes()).divide(BigDecimal.valueOf(60), 2, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal getTotalServicios() {
        return servicios.stream().map(ReservacionSalonServicio::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Salón + servicios, sin impuestos. */
    public BigDecimal getSubtotalEvento() {
        return subtotalSalon.add(getTotalServicios());
    }

    public boolean esCancelable() {
        String e = estado.getNombre();
        return EstadoReservacion.PENDIENTE.equals(e) || EstadoReservacion.CONFIRMADA.equals(e);
    }

    public Integer getId() { return id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public Salon getSalon() { return salon; }
    public void setSalon(Salon salon) { this.salon = salon; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public TipoEvento getTipoEvento() { return tipoEvento; }
    public void setTipoEvento(TipoEvento tipoEvento) { this.tipoEvento = tipoEvento; }
    public EstadoReservacion getEstado() { return estado; }
    public void setEstado(EstadoReservacion estado) { this.estado = estado; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDate getFechaEvento() { return fechaEvento; }
    public void setFechaEvento(LocalDate fechaEvento) { this.fechaEvento = fechaEvento; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public Integer getNumInvitados() { return numInvitados; }
    public void setNumInvitados(Integer numInvitados) { this.numInvitados = numInvitados; }
    public BigDecimal getPrecioHora() { return precioHora; }
    public void setPrecioHora(BigDecimal precioHora) { this.precioHora = precioHora; }
    public BigDecimal getSubtotalSalon() { return subtotalSalon; }
    public void setSubtotalSalon(BigDecimal subtotalSalon) { this.subtotalSalon = subtotalSalon; }
    public BigDecimal getAnticipoRequerido() { return anticipoRequerido; }
    public void setAnticipoRequerido(BigDecimal anticipoRequerido) { this.anticipoRequerido = anticipoRequerido; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public List<ReservacionSalonServicio> getServicios() { return servicios; }
}
