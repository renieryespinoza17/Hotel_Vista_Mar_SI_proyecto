package hn.unah.hotelvistamar.dto;

import hn.unah.hotelvistamar.model.ReservacionSalon;

import java.time.LocalDate;
import java.util.List;

/** Una celda del calendario mensual de salones (RF-12). fecha null = celda vacía de relleno. */
public class DiaCalendario {

    private final LocalDate fecha;
    private final List<ReservacionSalon> eventos;
    private final boolean pasado;

    public DiaCalendario(LocalDate fecha, List<ReservacionSalon> eventos, boolean pasado) {
        this.fecha = fecha;
        this.eventos = eventos;
        this.pasado = pasado;
    }

    public LocalDate getFecha() { return fecha; }
    public List<ReservacionSalon> getEventos() { return eventos; }
    public boolean isPasado() { return pasado; }
    public int getDia() { return fecha == null ? 0 : fecha.getDayOfMonth(); }
}
