package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Categorías de servicios: aplican a huéspedes (Habitacion) o a eventos (Evento). */
@Entity
@Table(name = "categoria_servicio")
public class CategoriaServicio {

    public static final String HABITACION = "Habitacion";
    public static final String EVENTO = "Evento";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria")
    private Integer id;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "aplica_a", nullable = false)
    private String aplicaA;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getAplicaA() { return aplicaA; }
    public void setAplicaA(String aplicaA) { this.aplicaA = aplicaA; }
}
