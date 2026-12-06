package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** RF-27 · Abrir el turno de caja con el fondo inicial. */
public class AperturaCajaForm {

    @NotNull(message = "Indique el fondo inicial (puede ser 0).")
    @DecimalMin(value = "0.00", message = "El fondo no puede ser negativo.")
    @DecimalMax(value = "100000.00", message = "El fondo máximo es L 100,000.00.")
    @Digits(integer = 8, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal montoInicial;

    public BigDecimal getMontoInicial() { return montoInicial; }
    public void setMontoInicial(BigDecimal montoInicial) { this.montoInicial = montoInicial; }
}
