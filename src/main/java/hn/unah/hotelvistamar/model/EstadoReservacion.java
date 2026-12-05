package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Estados de una reservación de habitación o de salón. */
@Entity
@Table(name = "estado_reservacion")
public class EstadoReservacion {

    public static final String PENDIENTE = "Pendiente";
    public static final String CONFIRMADA = "Confirmada";
    public static final String EN_CURSO = "En curso";
    public static final String FINALIZADA = "Finalizada";
    public static final String CANCELADA = "Cancelada";
    public static final String NO_SE_PRESENTO = "No se presentó";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_res")
    private Integer id;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
