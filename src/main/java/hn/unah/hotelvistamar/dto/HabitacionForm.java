package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;

/** Datos del formulario de habitaciones (RF-03). */
public class HabitacionForm {

    private Integer id;

    @NotBlank(message = "El número de habitación es obligatorio.")
    @Size(max = 10, message = "El número no puede pasar de 10 caracteres.")
    @Pattern(regexp = "^[0-9A-Za-z-]*$", message = "Use solo números, letras o guion (ejemplo: 101, 2-B).")
    private String numero;

    @NotNull(message = "El piso es obligatorio.")
    @Min(value = 1, message = "El piso mínimo es 1.")
    @Max(value = 20, message = "El piso máximo es 20.")
    private Integer piso;

    @NotNull(message = "Seleccione el tipo de habitación.")
    private Integer idTipo;

    @NotNull(message = "Seleccione el estado.")
    private Integer idEstado;

    @Size(max = 200, message = "Las observaciones no pueden pasar de 200 caracteres.")
    private String observaciones;

    private boolean activo = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Integer getPiso() { return piso; }
    public void setPiso(Integer piso) { this.piso = piso; }
    public Integer getIdTipo() { return idTipo; }
    public void setIdTipo(Integer idTipo) { this.idTipo = idTipo; }
    public Integer getIdEstado() { return idEstado; }
    public void setIdEstado(Integer idEstado) { this.idEstado = idEstado; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
