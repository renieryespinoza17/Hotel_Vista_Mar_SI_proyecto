package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;

/** RF-24 · Reportar una tarea de limpieza o mantenimiento. */
public class TareaForm {

    @NotNull(message = "Seleccione la habitación.")
    private Integer idHabitacion;

    @NotNull(message = "Seleccione el tipo de tarea.")
    private Integer idTipo;

    @NotBlank(message = "Seleccione la prioridad.")
    @Pattern(regexp = "Alta|Media|Baja", message = "La prioridad debe ser Alta, Media o Baja.")
    private String prioridad = "Media";

    @NotBlank(message = "Describa el trabajo o el desperfecto.")
    @Size(min = 10, max = 255, message = "La descripción debe tener entre 10 y 255 caracteres.")
    private String descripcion;

    /** Opcional: empleado de mantenimiento responsable. */
    private Integer idAsignado;

    public Integer getIdHabitacion() { return idHabitacion; }
    public void setIdHabitacion(Integer idHabitacion) { this.idHabitacion = idHabitacion; }
    public Integer getIdTipo() { return idTipo; }
    public void setIdTipo(Integer idTipo) { this.idTipo = idTipo; }
    public String getPrioridad() { return prioridad; }
    public void setPrioridad(String prioridad) { this.prioridad = prioridad; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Integer getIdAsignado() { return idAsignado; }
    public void setIdAsignado(Integer idAsignado) { this.idAsignado = idAsignado; }
}
