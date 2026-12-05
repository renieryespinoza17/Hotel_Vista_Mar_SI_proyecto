package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Detalle de la reservación: una habitación con el precio que se aplicó (histórico) y su check-in y check-out. */
@Entity
@Table(name = "reservacion_habitacion")
public class ReservacionHabitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_res_hab")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_reservacion", nullable = false)
    private Reservacion reservacion;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_habitacion", nullable = false)
    private Habitacion habitacion;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_temporada")
    private Temporada temporada;

    @Column(name = "precio_noche", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioNoche;

    @Column(name = "subtotal_alojamiento", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotalAlojamiento;

    @Column(name = "recargo_checkin", nullable = false, precision = 10, scale = 2)
    private BigDecimal recargoCheckin = BigDecimal.ZERO;

    @Column(name = "checkin_real")
    private LocalDateTime checkinReal;

    @Column(name = "checkout_real")
    private LocalDateTime checkoutReal;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Reservacion getReservacion() { return reservacion; }
    public void setReservacion(Reservacion reservacion) { this.reservacion = reservacion; }
    public Habitacion getHabitacion() { return habitacion; }
    public void setHabitacion(Habitacion habitacion) { this.habitacion = habitacion; }
    public Temporada getTemporada() { return temporada; }
    public void setTemporada(Temporada temporada) { this.temporada = temporada; }
    public BigDecimal getPrecioNoche() { return precioNoche; }
    public void setPrecioNoche(BigDecimal precioNoche) { this.precioNoche = precioNoche; }
    public BigDecimal getSubtotalAlojamiento() { return subtotalAlojamiento; }
    public void setSubtotalAlojamiento(BigDecimal subtotalAlojamiento) { this.subtotalAlojamiento = subtotalAlojamiento; }
    public BigDecimal getRecargoCheckin() { return recargoCheckin; }
    public void setRecargoCheckin(BigDecimal recargoCheckin) { this.recargoCheckin = recargoCheckin; }
    public LocalDateTime getCheckinReal() { return checkinReal; }
    public void setCheckinReal(LocalDateTime checkinReal) { this.checkinReal = checkinReal; }
    public LocalDateTime getCheckoutReal() { return checkoutReal; }
    public void setCheckoutReal(LocalDateTime checkoutReal) { this.checkoutReal = checkoutReal; }
}
