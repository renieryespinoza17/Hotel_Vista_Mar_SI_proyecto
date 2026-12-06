package hn.unah.hotelvistamar.dto;

import java.math.BigDecimal;

/** Totales de un turno de caja por método de pago (RF-28). */
public class ResumenTurno {

    private final String metodo;
    private final int cobros;
    private final int reembolsos;
    private final BigDecimal montoCobros;
    private final BigDecimal montoReembolsos;

    public ResumenTurno(String metodo, int cobros, int reembolsos, BigDecimal montoCobros, BigDecimal montoReembolsos) {
        this.metodo = metodo;
        this.cobros = cobros;
        this.reembolsos = reembolsos;
        this.montoCobros = montoCobros;
        this.montoReembolsos = montoReembolsos;
    }

    public String getMetodo() { return metodo; }
    public int getCobros() { return cobros; }
    public int getReembolsos() { return reembolsos; }
    public BigDecimal getMontoCobros() { return montoCobros; }
    public BigDecimal getMontoReembolsos() { return montoReembolsos; }
    public BigDecimal getNeto() { return montoCobros.subtract(montoReembolsos); }
}
