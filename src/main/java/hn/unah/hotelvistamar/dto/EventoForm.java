package hn.unah.hotelvistamar.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** RF-13, RF-14 · Cotización y registro de un evento en un salón. */
public class EventoForm {

    @NotNull(message = "Seleccione el salón.")
    private Integer idSalon;

    @NotNull(message = "La fecha del evento es obligatoria.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaEvento;

    @NotNull(message = "Indique la hora de inicio.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;

    @NotNull(message = "Indique la hora de fin.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaFin;

    @NotNull(message = "Indique el número de invitados.")
    @Min(value = 1, message = "Debe haber al menos 1 invitado.")
    @Max(value = 2000, message = "El número de invitados no es válido.")
    private Integer numInvitados;

    @NotNull(message = "Seleccione el tipo de evento.")
    private Integer idTipoEvento;

    /** Obligatorio solo al registrar; para cotizar no hace falta. */
    private Integer idCliente;

    @Size(max = 255, message = "Las observaciones no pueden pasar de 255 caracteres.")
    private String observaciones;

    /** Una línea por cada servicio de eventos del catálogo; cantidad vacía o 0 = no se contrata. */
    @Valid
    private List<LineaServicio> servicios = new ArrayList<>();

    public Integer getIdSalon() { return idSalon; }
    public void setIdSalon(Integer idSalon) { this.idSalon = idSalon; }
    public LocalDate getFechaEvento() { return fechaEvento; }
    public void setFechaEvento(LocalDate fechaEvento) { this.fechaEvento = fechaEvento; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public Integer getNumInvitados() { return numInvitados; }
    public void setNumInvitados(Integer numInvitados) { this.numInvitados = numInvitados; }
    public Integer getIdTipoEvento() { return idTipoEvento; }
    public void setIdTipoEvento(Integer idTipoEvento) { this.idTipoEvento = idTipoEvento; }
    public Integer getIdCliente() { return idCliente; }
    public void setIdCliente(Integer idCliente) { this.idCliente = idCliente; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public List<LineaServicio> getServicios() { return servicios; }
    public void setServicios(List<LineaServicio> servicios) { this.servicios = servicios; }
}
