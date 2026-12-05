package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Catálogo de documentos de identificación: DNI, Pasaporte, Carné de residente. */
@Entity
@Table(name = "tipo_documento")
public class TipoDocumento {

    public static final String DNI = "DNI";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_doc")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 30)
    private String nombre;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
