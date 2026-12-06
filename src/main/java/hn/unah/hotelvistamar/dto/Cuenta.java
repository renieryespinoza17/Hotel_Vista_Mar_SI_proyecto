package hn.unah.hotelvistamar.dto;

import hn.unah.hotelvistamar.model.FacturaDetalle;

import java.math.BigDecimal;
import java.util.List;

/** Cuenta de una estadía antes de facturar: líneas, subtotal e impuestos (RF-11). */
public class Cuenta {

    private final List<FacturaDetalle> lineas;
    private final BigDecimal subtotal;
    private final BigDecimal baseTurismo;
    private final BigDecimal isv;
    private final BigDecimal impuestoTurismo;
    private final BigDecimal total;

    public Cuenta(List<FacturaDetalle> lineas, BigDecimal subtotal, BigDecimal baseTurismo,
                  BigDecimal isv, BigDecimal impuestoTurismo, BigDecimal total) {
        this.lineas = lineas;
        this.subtotal = subtotal;
        this.baseTurismo = baseTurismo;
        this.isv = isv;
        this.impuestoTurismo = impuestoTurismo;
        this.total = total;
    }

    public List<FacturaDetalle> getLineas() { return lineas; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getBaseTurismo() { return baseTurismo; }
    public BigDecimal getIsv() { return isv; }
    public BigDecimal getImpuestoTurismo() { return impuestoTurismo; }
    public BigDecimal getTotal() { return total; }
}
