package hn.unah.hotelvistamar.service;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/** Formato y validaciones de los reportes del gerente. */
class ReporteServiceTest {

    private final ReporteService servicio = new ReporteService(mock(JdbcTemplate.class));

    @Test
    void formateaLempirasYPorcentajes() {
        assertEquals("L 52,037.50", ReporteService.lempiras(new BigDecimal("52037.5")));
        assertEquals("1,234", ReporteService.entero(1234));
        assertEquals("33.3 %", ReporteService.pct(ReporteService.porcentaje(1, 3)));
        assertEquals(0.0, ReporteService.porcentaje(5, 0));
    }

    @Test
    void muestraLaDuracionEnPalabras() {
        assertEquals("45 min", ReporteService.duracion(45));
        assertEquals("1 h 15 min", ReporteService.duracion(75));
        assertEquals("2 h", ReporteService.duracion(120));
        assertEquals("3 d 2 h", ReporteService.duracion(74 * 60));
    }

    @Test
    void nombraLosMesesEnEspanol() {
        assertEquals("Diciembre 2026", ReporteService.mes(YearMonth.of(2026, 12)));
    }

    @Test
    void rechazaRangosInvalidos() {
        LocalDate hoy = LocalDate.now();
        assertThrows(ReglaNegocioException.class, () -> servicio.validarRango(hoy, hoy.minusDays(1)));
        assertThrows(ReglaNegocioException.class, () -> servicio.validarRango(hoy.minusYears(4), hoy));
        assertThrows(ReglaNegocioException.class, () -> servicio.validarRango(null, hoy));
        assertDoesNotThrow(() -> servicio.validarRango(hoy.minusMonths(6), hoy));
    }

    @Test
    void rechazaUnReporteQueNoExiste() {
        LocalDate hoy = LocalDate.now();
        assertThrows(ReglaNegocioException.class, () -> servicio.generar("inventado", hoy, hoy));
    }
}
