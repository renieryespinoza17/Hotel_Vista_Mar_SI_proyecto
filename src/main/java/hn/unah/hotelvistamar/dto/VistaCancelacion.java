package hn.unah.hotelvistamar.dto;

import hn.unah.hotelvistamar.model.PoliticaCancelacion;

import java.math.BigDecimal;

/** Lo que pasaría si se cancela hoy: política que aplica, lo pagado, el reembolso y lo que retiene el hotel. */
public class VistaCancelacion {

    private final long diasAnticipacion;
    private final PoliticaCancelacion politica;
    private final BigDecimal montoPagado;
    private final BigDecimal reembolso;
    private final BigDecimal retenido;

    public VistaCancelacion(long diasAnticipacion, PoliticaCancelacion politica, BigDecimal montoPagado,
                            BigDecimal reembolso, BigDecimal retenido) {
        this.diasAnticipacion = diasAnticipacion;
        this.politica = politica;
        this.montoPagado = montoPagado;
        this.reembolso = reembolso;
        this.retenido = retenido;
    }

    public long getDiasAnticipacion() { return diasAnticipacion; }
    public PoliticaCancelacion getPolitica() { return politica; }
    public BigDecimal getMontoPagado() { return montoPagado; }
    public BigDecimal getReembolso() { return reembolso; }
    public BigDecimal getRetenido() { return retenido; }
}
