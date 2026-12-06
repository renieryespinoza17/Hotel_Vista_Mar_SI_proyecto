package hn.unah.hotelvistamar.dto;

import hn.unah.hotelvistamar.model.ReservacionSalonServicio;
import hn.unah.hotelvistamar.model.Salon;

import java.math.BigDecimal;
import java.util.List;

/** RF-13 · Desglose del precio de un evento antes de registrarlo. */
public class CotizacionEvento {

    private final Salon salon;
    private final BigDecimal horas;
    private final BigDecimal subtotalSalon;
    private final List<ReservacionSalonServicio> servicios;
    private final BigDecimal subtotal;
    private final BigDecimal isv;
    private final BigDecimal total;
    private final BigDecimal anticipo;

    public CotizacionEvento(Salon salon, BigDecimal horas, BigDecimal subtotalSalon, List<ReservacionSalonServicio> servicios,
                            BigDecimal subtotal, BigDecimal isv, BigDecimal total, BigDecimal anticipo) {
        this.salon = salon;
        this.horas = horas;
        this.subtotalSalon = subtotalSalon;
        this.servicios = servicios;
        this.subtotal = subtotal;
        this.isv = isv;
        this.total = total;
        this.anticipo = anticipo;
    }

    public Salon getSalon() { return salon; }
    public BigDecimal getHoras() { return horas; }
    public BigDecimal getSubtotalSalon() { return subtotalSalon; }
    public List<ReservacionSalonServicio> getServicios() { return servicios; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getIsv() { return isv; }
    public BigDecimal getTotal() { return total; }
    public BigDecimal getAnticipo() { return anticipo; }
}
