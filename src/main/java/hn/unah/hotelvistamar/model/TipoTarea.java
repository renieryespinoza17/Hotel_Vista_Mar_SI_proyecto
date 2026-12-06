package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Tipos de tarea: limpieza de salida, limpieza diaria, mantenimiento correctivo y preventivo. */
@Entity
@Table(name = "tipo_tarea")
public class TipoTarea {

    public static final String LIMPIEZA_SALIDA = "Limpieza de salida";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_tarea")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 40)
    private String nombre;

    /** true si la habitación sale de venta (estado Mantenimiento) mientras dura la tarea. */
    @Column(name = "bloquea_habitacion", nullable = false)
    private Boolean bloqueaHabitacion = Boolean.FALSE;

    public boolean esLimpieza() {
        return nombre != null && nombre.toLowerCase().startsWith("limpieza");
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public Boolean getBloqueaHabitacion() { return bloqueaHabitacion; }
}
