package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Línea de la factura: Alojamiento, Recargo, Servicio o Salon. */
@Entity
@Table(name = "factura_detalle")
public class FacturaDetalle {

    public static final String ALOJAMIENTO = "Alojamiento";
    public static final String RECARGO = "Recargo";
    public static final String SERVICIO = "Servicio";
    public static final String SALON = "Salon";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_factura", nullable = false)
    private Factura factura;

    @Column(name = "tipo_linea", nullable = false, length = 12)
    private String tipoLinea;

    @Column(name = "concepto", nullable = false, length = 150)
    private String concepto;

    @Column(name = "cantidad", nullable = false, precision = 8, scale = 2)
    private BigDecimal cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    public FacturaDetalle() {
    }

    public FacturaDetalle(String tipoLinea, String concepto, BigDecimal cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
        this.tipoLinea = tipoLinea;
        this.concepto = concepto.length() > 150 ? concepto.substring(0, 150) : concepto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = subtotal;
    }

    public Integer getId() { return id; }
    public Factura getFactura() { return factura; }
    public void setFactura(Factura factura) { this.factura = factura; }
    public String getTipoLinea() { return tipoLinea; }
    public String getConcepto() { return concepto; }
    public BigDecimal getCantidad() { return cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public BigDecimal getSubtotal() { return subtotal; }
}
