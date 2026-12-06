package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Cancelación de una reservación de habitación o de salón, con el reembolso calculado (RF-16, RF-31). */
@Entity
@Table(name = "cancelacion")
public class Cancelacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cancelacion")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_reservacion")
    private Reservacion reservacion;

    /** Evento cancelado. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_res_salon")
    private ReservacionSalon reservacionSalon;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_politica", nullable = false)
    private PoliticaCancelacion politica;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_cancelacion", insertable = false, updatable = false)
    private LocalDateTime fechaCancelacion;

    @Column(name = "motivo", nullable = false, length = 200)
    private String motivo;

    @Column(name = "monto_pagado", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoPagado = BigDecimal.ZERO;

    @Column(name = "monto_reembolso", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoReembolso = BigDecimal.ZERO;

    @Column(name = "monto_retenido", nullable = false, precision = 10, scale = 2)
    private BigDecimal montoRetenido = BigDecimal.ZERO;

    public Integer getId() { return id; }
    public Reservacion getReservacion() { return reservacion; }
    public void setReservacion(Reservacion reservacion) { this.reservacion = reservacion; }
    public ReservacionSalon getReservacionSalon() { return reservacionSalon; }
    public void setReservacionSalon(ReservacionSalon reservacionSalon) { this.reservacionSalon = reservacionSalon; }
    public PoliticaCancelacion getPolitica() { return politica; }
    public void setPolitica(PoliticaCancelacion politica) { this.politica = politica; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDateTime getFechaCancelacion() { return fechaCancelacion; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public BigDecimal getMontoPagado() { return montoPagado; }
    public void setMontoPagado(BigDecimal montoPagado) { this.montoPagado = montoPagado; }
    public BigDecimal getMontoReembolso() { return montoReembolso; }
    public void setMontoReembolso(BigDecimal montoReembolso) { this.montoReembolso = montoReembolso; }
    public BigDecimal getMontoRetenido() { return montoRetenido; }
    public void setMontoRetenido(BigDecimal montoRetenido) { this.montoRetenido = montoRetenido; }
}
