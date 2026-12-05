package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Estado físico de la habitación: Disponible, Ocupada, Sucia, En limpieza, Mantenimiento. */
@Entity
@Table(name = "estado_habitacion")
public class EstadoHabitacion {

    public static final String DISPONIBLE = "Disponible";
    public static final String OCUPADA = "Ocupada";
    public static final String SUCIA = "Sucia";
    public static final String EN_LIMPIEZA = "En limpieza";
    public static final String MANTENIMIENTO = "Mantenimiento";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_hab")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 30)
    private String nombre;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
