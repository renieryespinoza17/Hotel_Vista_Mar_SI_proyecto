package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/** RF-32 · Temporadas con ajuste de precio. */
public class TemporadaForm {

    private Integer id;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 40, message = "El nombre no puede pasar de 40 caracteres.")
    private String nombre;

    @NotNull(message = "La fecha de inicio es obligatoria.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaInicio;

    @NotNull(message = "La fecha de fin es obligatoria.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaFin;

    @NotNull(message = "El ajuste es obligatorio.")
    @DecimalMin(value = "-50.00", message = "El descuento máximo es de 50 %.")
    @DecimalMax(value = "100.00", message = "El aumento máximo es de 100 %.")
    @Digits(integer = 3, fraction = 2, message = "Use como máximo 2 decimales.")
    private BigDecimal ajustePorcentaje;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public BigDecimal getAjustePorcentaje() { return ajustePorcentaje; }
    public void setAjustePorcentaje(BigDecimal ajustePorcentaje) { this.ajustePorcentaje = ajustePorcentaje; }
}
