package hn.unah.hotelvistamar.dto;

import hn.unah.hotelvistamar.model.Habitacion;
import hn.unah.hotelvistamar.model.Temporada;

import java.math.BigDecimal;

/** Precio de una habitación para un rango de fechas, ya con el ajuste de temporada de cada noche (RF-32). */
public class Cotizacion {

    private final Habitacion habitacion;
    private final long noches;
    private final BigDecimal precioNoche;      // promedio por noche, el que se guarda en la reservación
    private final BigDecimal subtotal;
    private final Temporada temporada;          // temporada aplicada (null si ninguna)
    private final long nochesEnTemporada;

    public Cotizacion(Habitacion habitacion, long noches, BigDecimal precioNoche, BigDecimal subtotal,
                      Temporada temporada, long nochesEnTemporada) {
        this.habitacion = habitacion;
        this.noches = noches;
        this.precioNoche = precioNoche;
        this.subtotal = subtotal;
        this.temporada = temporada;
        this.nochesEnTemporada = nochesEnTemporada;
    }

    public Habitacion getHabitacion() { return habitacion; }
    public long getNoches() { return noches; }
    public BigDecimal getPrecioNoche() { return precioNoche; }
    public BigDecimal getSubtotal() { return subtotal; }
    public Temporada getTemporada() { return temporada; }
    public long getNochesEnTemporada() { return nochesEnTemporada; }
}
