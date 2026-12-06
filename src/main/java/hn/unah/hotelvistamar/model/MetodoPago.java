package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Catálogo de métodos de pago: Efectivo, Tarjeta, Transferencia, Depósito. */
@Entity
@Table(name = "metodo_pago")
public class MetodoPago {

    public static final String EFECTIVO = "Efectivo";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_metodo")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 30)
    private String nombre;

    /** true si hay que anotar el voucher o el número de transferencia. */
    @Column(name = "requiere_referencia", nullable = false)
    private Boolean requiereReferencia = Boolean.FALSE;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Boolean getRequiereReferencia() { return requiereReferencia; }
    public void setRequiereReferencia(Boolean requiereReferencia) { this.requiereReferencia = requiereReferencia; }
}
