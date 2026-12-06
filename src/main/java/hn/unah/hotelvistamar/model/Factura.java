package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Factura con número fiscal del CAI vigente (RF-11, RF-30). Nunca se borra: solo se anula (RF-34). */
@Entity
@Table(name = "factura")
public class Factura {

    public static final String EMITIDA = "Emitida";
    public static final String ANULADA = "Anulada";
    public static final String ANTICIPO = "Anticipo";
    public static final String FINAL = "Final";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_factura")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_cai", nullable = false)
    private Cai cai;

    @Column(name = "numero", nullable = false, length = 19)
    private String numero;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_cliente", nullable = false)
    private Cliente cliente;

    // EAGER con consulta aparte: la factura muestra el código de la reservación y la reservación trae sus habitaciones
    @ManyToOne(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SELECT)
    @JoinColumn(name = "id_reservacion")
    private Reservacion reservacion;

    /** Evento facturado (anticipo o saldo). */
    @ManyToOne(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SELECT)
    @JoinColumn(name = "id_res_salon")
    private ReservacionSalon reservacionSalon;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "tipo", nullable = false, length = 10)
    private String tipo = FINAL;

    @Column(name = "fecha_emision", insertable = false, updatable = false)
    private LocalDateTime fechaEmision;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "isv", nullable = false, precision = 10, scale = 2)
    private BigDecimal isv;

    @Column(name = "impuesto_turismo", nullable = false, precision = 10, scale = 2)
    private BigDecimal impuestoTurismo = BigDecimal.ZERO;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "estado", nullable = false, length = 10)
    private String estado = EMITIDA;

    @OneToMany(mappedBy = "factura", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @OrderBy("id")
    private List<FacturaDetalle> detalles = new ArrayList<>();

    public void agregarDetalle(FacturaDetalle d) {
        d.setFactura(this);
        detalles.add(d);
    }

    public boolean isAnulada() {
        return ANULADA.equals(estado);
    }

    public Integer getId() { return id; }
    public Cai getCai() { return cai; }
    public void setCai(Cai cai) { this.cai = cai; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Reservacion getReservacion() { return reservacion; }
    public void setReservacion(Reservacion reservacion) { this.reservacion = reservacion; }
    public ReservacionSalon getReservacionSalon() { return reservacionSalon; }
    public void setReservacionSalon(ReservacionSalon reservacionSalon) { this.reservacionSalon = reservacionSalon; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public LocalDateTime getFechaEmision() { return fechaEmision; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getIsv() { return isv; }
    public void setIsv(BigDecimal isv) { this.isv = isv; }
    public BigDecimal getImpuestoTurismo() { return impuestoTurismo; }
    public void setImpuestoTurismo(BigDecimal impuestoTurismo) { this.impuestoTurismo = impuestoTurismo; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public List<FacturaDetalle> getDetalles() { return detalles; }
}
