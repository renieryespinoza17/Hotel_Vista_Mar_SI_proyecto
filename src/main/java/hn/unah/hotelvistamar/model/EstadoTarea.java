package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Estados de una tarea: Pendiente, En proceso, Terminada, Cancelada. */
@Entity
@Table(name = "estado_tarea")
public class EstadoTarea {

    public static final String PENDIENTE = "Pendiente";
    public static final String EN_PROCESO = "En proceso";
    public static final String TERMINADA = "Terminada";
    public static final String CANCELADA = "Cancelada";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_tarea")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 20)
    private String nombre;

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
}
