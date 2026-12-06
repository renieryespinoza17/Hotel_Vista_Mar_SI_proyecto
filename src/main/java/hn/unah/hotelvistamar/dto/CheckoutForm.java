package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** RF-10 · Datos del cobro al hacer el check-out. */
public class CheckoutForm {

    @NotNull(message = "Seleccione el método de pago.")
    private Integer idMetodo;

    @Size(max = 40, message = "La referencia no puede pasar de 40 caracteres.")
    private String referencia;

    /** Solo para efectivo: lo que entrega el cliente, para calcular el cambio. */
    @DecimalMin(value = "0.00", message = "El monto recibido no puede ser negativo.")
    @Digits(integer = 8, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal efectivoRecibido;

    public Integer getIdMetodo() { return idMetodo; }
    public void setIdMetodo(Integer idMetodo) { this.idMetodo = idMetodo; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String referencia) { this.referencia = referencia; }
    public BigDecimal getEfectivoRecibido() { return efectivoRecibido; }
    public void setEfectivoRecibido(BigDecimal efectivoRecibido) { this.efectivoRecibido = efectivoRecibido; }
}
