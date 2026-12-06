package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Catálogo de tipos de evento: Boda, Quince años, Conferencia… */
@Entity
@Table(name = "tipo_evento")
public class TipoEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_evento")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 40)
    private String nombre;

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
