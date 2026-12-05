package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Datos del formulario de tipos de habitación (RF-03). */
public class TipoHabitacionForm {

    private Integer id;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 40, message = "El nombre no puede pasar de 40 caracteres.")
    private String nombre;

    @Size(max = 200, message = "La descripción no puede pasar de 200 caracteres.")
    private String descripcion;

    @NotNull(message = "La capacidad es obligatoria.")
    @Min(value = 1, message = "La capacidad mínima es 1 persona.")
    @Max(value = 12, message = "La capacidad máxima es 12 personas.")
    private Integer capacidadMax;

    @NotNull(message = "El precio base es obligatorio.")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor que cero.")
    @Digits(integer = 8, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal precioBase;

    @NotNull(message = "El recargo es obligatorio (puede ser 0).")
    @DecimalMin(value = "0.00", message = "El recargo no puede ser negativo.")
    @Digits(integer = 8, fraction = 2, message = "Use como máximo 2 decimales.")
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
}
