package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Catálogo de roles: Administrador, Recepcionista y Mantenimiento. */
@Entity
@Table(name = "rol")
public class Rol {

    public static final String ADMINISTRADOR = "Administrador";
    public static final String RECEPCIONISTA = "Recepcionista";
    public static final String MANTENIMIENTO = "Mantenimiento";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rol")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 30)
    private String nombre;

    @Column(name = "descripcion", length = 150)
    private String descripcion;

    /** Nombre del rol para Spring Security: ROLE_ADMINISTRADOR, ROLE_RECEPCIONISTA, ROLE_MANTENIMIENTO. */
    public String getAuthority() {
        return "ROLE_" + nombre.toUpperCase();
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
