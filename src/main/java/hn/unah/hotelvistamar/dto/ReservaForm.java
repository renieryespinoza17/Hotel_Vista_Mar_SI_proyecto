package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** RF-05, RF-06 · Búsqueda de disponibilidad y registro de una reservación con una o varias habitaciones. */
public class ReservaForm {

    @NotNull(message = "La fecha de entrada es obligatoria.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaEntrada;

    @NotNull(message = "La fecha de salida es obligatoria.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaSalida;

    /** Filtro opcional de la búsqueda. */
    private Integer idTipo;

    @NotNull(message = "Seleccione el cliente.")
    private Integer idCliente;

    @NotNull(message = "Seleccione el canal por el que llegó la reservación.")
    private Integer idCanal;

    @NotNull(message = "Indique el número de adultos.")
    @Min(value = 1, message = "Debe haber al menos un adulto.")
    @Max(value = 40, message = "El máximo es 40 adultos por reservación.")
    private Integer numAdultos = 1;

    @NotNull(message = "Indique el número de niños (puede ser 0).")
    @Min(value = 0, message = "El número de niños no puede ser negativo.")
    @Max(value = 40, message = "El máximo es 40 niños por reservación.")
    private Integer numNinos = 0;

    @Size(max = 255, message = "Las observaciones no pueden pasar de 255 caracteres.")
    private String observaciones;

    /** true = Confirmada; false = Pendiente (por ejemplo, a la espera de un depósito). */
    private boolean confirmada = true;

    @NotEmpty(message = "Seleccione al menos una habitación.")
    private List<Integer> habitaciones = new ArrayList<>();

    public int getHuespedes() {
        return (numAdultos == null ? 0 : numAdultos) + (numNinos == null ? 0 : numNinos);
    }

    public LocalDate getFechaEntrada() { return fechaEntrada; }
    public void setFechaEntrada(LocalDate fechaEntrada) { this.fechaEntrada = fechaEntrada; }
    public LocalDate getFechaSalida() { return fechaSalida; }
    public void setFechaSalida(LocalDate fechaSalida) { this.fechaSalida = fechaSalida; }
    public Integer getIdTipo() { return idTipo; }
    public void setIdTipo(Integer idTipo) { this.idTipo = idTipo; }
    public Integer getIdCliente() { return idCliente; }
    public void setIdCliente(Integer idCliente) { this.idCliente = idCliente; }
    public Integer getIdCanal() { return idCanal; }
    public void setIdCanal(Integer idCanal) { this.idCanal = idCanal; }
    public Integer getNumAdultos() { return numAdultos; }
    public void setNumAdultos(Integer numAdultos) { this.numAdultos = numAdultos; }
    public Integer getNumNinos() { return numNinos; }
    public void setNumNinos(Integer numNinos) { this.numNinos = numNinos; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public boolean isConfirmada() { return confirmada; }
    public void setConfirmada(boolean confirmada) { this.confirmada = confirmada; }
    public List<Integer> getHabitaciones() { return habitaciones; }
    public void setHabitaciones(List<Integer> habitaciones) { this.habitaciones = habitaciones; }
}
