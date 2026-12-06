package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

/** Servicio de eventos con la cantidad que se quiere contratar. */
public class LineaServicio {

    private Integer idServicio;

    @DecimalMin(value = "0", message = "La cantidad no puede ser negativa.")
    @DecimalMax(value = "5000", message = "La cantidad máxima es 5000.")
    @Digits(integer = 4, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal cantidad;

    public LineaServicio() {
    }

    public LineaServicio(Integer idServicio, BigDecimal cantidad) {
        this.idServicio = idServicio;
        this.cantidad = cantidad;
    }

    public boolean isContratado() {
        return cantidad != null && cantidad.signum() > 0;
    }

    public Integer getIdServicio() { return idServicio; }
    public void setIdServicio(Integer idServicio) { this.idServicio = idServicio; }
    public BigDecimal getCantidad() { return cantidad; }
    public void setCantidad(BigDecimal cantidad) { this.cantidad = cantidad; }
}
