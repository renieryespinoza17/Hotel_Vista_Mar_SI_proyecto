package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** RF-16, RF-31 · Políticas de cancelación. */
public class PoliticaForm {

    private Integer id;

    @NotBlank(message = "Indique si aplica a habitaciones o a eventos.")
    @Pattern(regexp = "Habitacion|Evento", message = "Indique si aplica a habitaciones o a eventos.")
    private String aplicaA;

    @NotNull(message = "Los días de anticipación son obligatorios.")
    @Min(value = 0, message = "Los días no pueden ser negativos.")
    @Max(value = 365, message = "El máximo es 365 días.")
    private Integer diasMinAnticipacion;

    @NotNull(message = "El porcentaje es obligatorio.")
    @DecimalMin(value = "0.00", message = "El porcentaje mínimo es 0 %.")
    @DecimalMax(value = "100.00", message = "El porcentaje máximo es 100 %.")
    @Digits(integer = 3, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal porcentajeReembolso;

    @NotBlank(message = "La descripción es obligatoria.")
    @Size(max = 150, message = "La descripción no puede pasar de 150 caracteres.")
    private String descripcion;

    private boolean activo = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getAplicaA() { return aplicaA; }
    public void setAplicaA(String aplicaA) { this.aplicaA = aplicaA; }
    public Integer getDiasMinAnticipacion() { return diasMinAnticipacion; }
    public void setDiasMinAnticipacion(Integer diasMinAnticipacion) { this.diasMinAnticipacion = diasMinAnticipacion; }
    public BigDecimal getPorcentajeReembolso() { return porcentajeReembolso; }
    public void setPorcentajeReembolso(BigDecimal porcentajeReembolso) { this.porcentajeReembolso = porcentajeReembolso; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
