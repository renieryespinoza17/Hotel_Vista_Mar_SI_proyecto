package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** RF-28 · Cerrar el turno con el efectivo contado. */
public class CierreCajaForm {

    @NotNull(message = "Indique el efectivo contado.")
    @DecimalMin(value = "0.00", message = "El efectivo contado no puede ser negativo.")
    @Digits(integer = 8, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal efectivoContado;

    @Size(max = 255, message = "La justificación no puede pasar de 255 caracteres.")
    private String observaciones;

    public BigDecimal getEfectivoContado() { return efectivoContado; }
    public void setEfectivoContado(BigDecimal efectivoContado) { this.efectivoContado = efectivoContado; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}
