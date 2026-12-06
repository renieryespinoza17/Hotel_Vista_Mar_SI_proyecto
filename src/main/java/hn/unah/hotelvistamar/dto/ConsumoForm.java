package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** RF-09 · Cargar un servicio a una habitación ocupada. */
public class ConsumoForm {

    @NotNull(message = "Seleccione la habitación.")
    private Integer idResHab;

    @NotNull(message = "Seleccione el servicio.")
    private Integer idServicio;

    @NotNull(message = "Indique la cantidad.")
    @DecimalMin(value = "0.01", message = "La cantidad debe ser mayor que cero.")
    @DecimalMax(value = "999", message = "La cantidad máxima es 999.")
    @Digits(integer = 3, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal cantidad = BigDecimal.ONE;

    public Integer getIdResHab() { return idResHab; }
    public void setIdResHab(Integer idResHab) { this.idResHab = idResHab; }
    public Integer getIdServicio() { return idServicio; }
    public void setIdServicio(Integer idServicio) { this.idServicio = idServicio; }
    public BigDecimal getCantidad() { return cantidad; }
    public void setCantidad(BigDecimal cantidad) { this.cantidad = cantidad; }
}
