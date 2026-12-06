package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.Reporte;
import hn.unah.hotelvistamar.dto.Tabla;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** La exportación produce un PDF válido, también con tablas anchas (página horizontal) y tablas vacías. */
class PdfServiceTest {

    @Test
    void generaUnPdfConIndicadoresYTablas() {
        Reporte r = new Reporte("prueba", "Reporte de prueba", "RF-17", "Descripción con tildes: ocupación, año, señal.",
                LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31));
        r.indicador("Ocupación promedio", "45.0 %");
        r.tabla(new Tabla("Ancha", "Mes", "#A", "#B", "#C", "#D", "#E", "#F", "#G")
                .fila("Julio 2026", "1", "2", "3", "4", "5", "6", "7")
                .total("Total", "1", "2", "3", "4", "5", "6", "7")
                .nota("Nota al pie"));
        r.tabla(new Tabla("Vacía", "Columna"));
        byte[] pdf = new PdfService().generar(r, "Gerente General");
        assertTrue(pdf.length > 1000);
        assertTrue(new String(pdf, 0, 5, StandardCharsets.US_ASCII).startsWith("%PDF"));
    }
}
