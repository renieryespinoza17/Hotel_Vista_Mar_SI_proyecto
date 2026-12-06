package hn.unah.hotelvistamar.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** Reglas sencillas que viven en las entidades. */
class ModeloTest {

    @Test
    void elCaiCalculaLosNumerosDisponiblesYElRango() {
        Cai c = new Cai();
        c.setPrefijo("000-001-01-");
        c.setCorrelativoInicial(1);
        c.setCorrelativoFinal(5000);
        c.setCorrelativoActual(3);
        c.setFechaLimite(LocalDate.now().plusYears(1));
        assertEquals(4997, c.disponibles());
        assertEquals("000-001-01-00000001 al 000-001-01-00005000", c.rango());
        assertFalse(c.proximoAVencer());
        c.setFechaLimite(LocalDate.now().plusDays(10));
        assertTrue(c.proximoAVencer());
    }

    @Test
    void elEventoCalculaHorasYSubtotal() {
        ReservacionSalon r = new ReservacionSalon();
        r.setHoraInicio(LocalTime.of(8, 0));
        r.setHoraFin(LocalTime.of(12, 30));
        r.setSubtotalSalon(new BigDecimal("6750.00"));
        ReservacionSalonServicio s = new ReservacionSalonServicio();
        s.setSubtotal(new BigDecimal("3000.00"));
        r.agregarServicio(s);
        assertEquals(new BigDecimal("4.50"), r.getHoras());
        assertEquals(new BigDecimal("9750.00"), r.getSubtotalEvento());
        assertSame(r, s.getReservacionSalon());
    }

    @Test
    void soloSeCancelanEventosPendientesOConfirmados() {
        ReservacionSalon r = new ReservacionSalon();
        EstadoReservacion e = new EstadoReservacion();
        r.setEstado(e);
        e.setNombre(EstadoReservacion.CONFIRMADA);
        assertTrue(r.esCancelable());
        e.setNombre(EstadoReservacion.FINALIZADA);
        assertFalse(r.esCancelable());
    }
}
