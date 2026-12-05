package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;

/** Canal por el que llegó la reservación (RF-33). */
@Entity
@Table(name = "canal_reserva")
public class CanalReserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_canal")
    private Integer id;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
