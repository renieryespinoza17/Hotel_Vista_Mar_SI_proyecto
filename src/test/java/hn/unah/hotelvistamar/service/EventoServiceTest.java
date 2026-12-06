package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.CotizacionEvento;
import hn.unah.hotelvistamar.dto.EventoForm;
import hn.unah.hotelvistamar.dto.LineaServicio;
import hn.unah.hotelvistamar.model.CategoriaServicio;
import hn.unah.hotelvistamar.model.Salon;
import hn.unah.hotelvistamar.model.Servicio;
import hn.unah.hotelvistamar.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** RF-13 y RF-14: cotización y reglas de un evento, sin base de datos (repositorios simulados con Mockito). */
class EventoServiceTest {

    private SalonRepository salones;
    private ServicioRepository servicios;
    private EventoService servicio;

    @BeforeEach
    void preparar() {
        salones = mock(SalonRepository.class);
        servicios = mock(ServicioRepository.class);
        servicio = new EventoService(mock(ReservacionSalonRepository.class), salones, mock(TipoEventoRepository.class),
                mock(ClienteRepository.class), servicios, mock(EstadoReservacionRepository.class),
                mock(PoliticaCancelacionRepository.class), mock(CancelacionRepository.class), mock(FacturacionService.class),
                mock(CajaService.class), mock(JdbcTemplate.class), mock(BitacoraService.class), mock(SesionService.class));

        Salon s = new Salon();
        s.setId(1);
        s.setNombre("Gran Salón Vista Mar");
        s.setCapacidad(200);
        s.setPrecioHora(new BigDecimal("5000.00"));
        s.setActivo(true);
        when(salones.findById(1)).thenReturn(Optional.of(s));

        CategoriaServicio catering = new CategoriaServicio();
        catering.setNombre("Catering");
        catering.setAplicaA(CategoriaServicio.EVENTO);
        when(servicios.findById(7)).thenReturn(Optional.of(servicio(7, "Menú plato fuerte", "350.00", "por persona", catering)));
        when(servicios.findById(6)).thenReturn(Optional.of(servicio(6, "Decoración premium", "8000.00", "por evento", catering)));

        CategoriaServicio alimentos = new CategoriaServicio();
        alimentos.setNombre("Alimentos");
        alimentos.setAplicaA(CategoriaServicio.HABITACION);
        when(servicios.findById(1)).thenReturn(Optional.of(servicio(1, "Desayuno buffet", "180.00", "por persona", alimentos)));
    }

    private static Servicio servicio(int id, String nombre, String precio, String unidad, CategoriaServicio cat) {
        Servicio s = new Servicio();
        s.setId(id);
        s.setNombre(nombre);
        s.setPrecio(new BigDecimal(precio));
        s.setUnidad(unidad);
        s.setCategoria(cat);
        s.setActivo(true);
        return s;
    }

    private EventoForm boda() {
        EventoForm f = new EventoForm();
        f.setIdSalon(1);
        f.setFechaEvento(LocalDate.now().plusDays(20));
        f.setHoraInicio(LocalTime.of(16, 0));
        f.setHoraFin(LocalTime.of(22, 0));
        f.setNumInvitados(150);
        f.setIdTipoEvento(1);
        f.setServicios(new java.util.ArrayList<>(List.of(
                new LineaServicio(6, BigDecimal.ONE), new LineaServicio(7, new BigDecimal("150")))));
        return f;
    }

    @Test
    void cotizaComoElEventoDePruebaDelScript() {
        // EV-2026-0001: 6 h × 5,000 + decoración 8,000 + 150 × 350 = 90,500; anticipo 45,250
        CotizacionEvento c = servicio.cotizar(boda());
        assertEquals(new BigDecimal("6.00"), c.getHoras());
        assertEquals(new BigDecimal("30000.00"), c.getSubtotalSalon());
        assertEquals(new BigDecimal("90500.00"), c.getSubtotal());
        assertEquals(new BigDecimal("13575.00"), c.getIsv());
        assertEquals(new BigDecimal("45250.00"), c.getAnticipo());
        assertEquals(2, c.getServicios().size());
    }

    @Test
    void cobraMediasHoras() {
        EventoForm f = boda();
        f.setHoraFin(LocalTime.of(22, 30));
        assertEquals(new BigDecimal("32500.00"), servicio.cotizar(f).getSubtotalSalon());
    }

    @Test
    void rechazaMasInvitadosQueLaCapacidad() {
        EventoForm f = boda();
        f.setNumInvitados(250);
        ReglaNegocioException e = assertThrows(ReglaNegocioException.class, () -> servicio.cotizar(f));
        assertEquals("numInvitados", e.getCampo());
    }

    @Test
    void rechazaEventosParaHoyOFechasPasadas() {
        EventoForm f = boda();
        f.setFechaEvento(LocalDate.now());
        assertEquals("fechaEvento", assertThrows(ReglaNegocioException.class, () -> servicio.cotizar(f)).getCampo());
    }

    @Test
    void rechazaHorasQueNoSonEnPuntoNiMedias() {
        EventoForm f = boda();
        f.setHoraInicio(LocalTime.of(16, 15));
        assertThrows(ReglaNegocioException.class, () -> servicio.cotizar(f));
    }

    @Test
    void rechazaHorarioInvertidoOFueraDeHorario() {
        EventoForm f = boda();
        f.setHoraInicio(LocalTime.of(22, 0));
        f.setHoraFin(LocalTime.of(20, 0));
        assertThrows(ReglaNegocioException.class, () -> servicio.cotizar(f));
        EventoForm g = boda();
        g.setHoraInicio(LocalTime.of(5, 0));
        assertThrows(ReglaNegocioException.class, () -> servicio.cotizar(g));
    }

    @Test
    void elServicioPorPersonaNoPasaDeLosInvitados() {
        EventoForm f = boda();
        f.getServicios().set(1, new LineaServicio(7, new BigDecimal("151")));
        assertEquals("servicios[1].cantidad", assertThrows(ReglaNegocioException.class, () -> servicio.cotizar(f)).getCampo());
    }

    @Test
    void elServicioPorEventoSeContrataUnaVez() {
        EventoForm f = boda();
        f.getServicios().set(0, new LineaServicio(6, new BigDecimal("2")));
        assertThrows(ReglaNegocioException.class, () -> servicio.cotizar(f));
    }

    @Test
    void noAceptaServiciosDeHabitacionEnUnEvento() {
        EventoForm f = boda();
        f.getServicios().add(new LineaServicio(1, new BigDecimal("10")));
        assertThrows(ReglaNegocioException.class, () -> servicio.cotizar(f));
    }

    @Test
    void lasLineasEnCeroNoSeContratan() {
        EventoForm f = boda();
        f.getServicios().set(0, new LineaServicio(6, BigDecimal.ZERO));
        assertEquals(1, servicio.cotizar(f).getServicios().size());
    }
}
