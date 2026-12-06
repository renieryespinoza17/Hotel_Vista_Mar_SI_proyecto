package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Tipos de habitación: aquí viven el precio base, la capacidad y el recargo por check-in anticipado. */
@Entity
@Table(name = "tipo_habitacion")
public class TipoHabitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo")
    private Integer id;

    @Column(name = "nombre", nullable = false, length = 40)
    private String nombre;

    @Column(name = "descripcion", length = 200)
    private String descripcion;

    @Column(name = "capacidad_max", nullable = false)
    private Integer capacidadMax;

    @Column(name = "precio_base", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioBase;

    @Column(name = "recargo_checkin", nullable = false, precision = 10, scale = 2)
    private BigDecimal recargoCheckin = BigDecimal.ZERO;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Integer getCapacidadMax() { return capacidadMax; }
    public void setCapacidadMax(Integer capacidadMax) { this.capacidadMax = capacidadMax; }
    public BigDecimal getPrecioBase() { return precioBase; }
    public void setPrecioBase(BigDecimal precioBase) { this.precioBase = precioBase; }
    public BigDecimal getRecargoCheckin() { return recargoCheckin; }
    public void setRecargoCheckin(BigDecimal recargoCheckin) { this.recargoCheckin = recargoCheckin; }

    /** Foto según el nombre (ver {@link Imagenes}). */
    public String getImagen() {
        return "/img/habitaciones/" + Imagenes.slug(getNombre()) + ".jpg";
    }
}
