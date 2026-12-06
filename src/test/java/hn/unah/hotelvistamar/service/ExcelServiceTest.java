package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.Grafico;
import hn.unah.hotelvistamar.dto.Reporte;
import hn.unah.hotelvistamar.dto.Tabla;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Los reportes se exportan a Excel con los montos como números. */
class ExcelServiceTest {

    @Test
    void reconoceMontosEnterosYPorcentajes() {
        assertEquals(1234.5, ExcelService.interpretar("L 1,234.50"));
        assertEquals(1234.5, ExcelService.interpretar("1,234.50"));
        assertEquals(1234L, ExcelService.interpretar("1,234"));
        assertEquals(new ExcelService.Porcentaje(0.45), ExcelService.interpretar("45.0 %"));
        assertEquals("—", ExcelService.interpretar("—"));
        assertEquals("1 h 15 min", ExcelService.interpretar("1 h 15 min"));
    }

    @Test
    void losNombresDeHojaSonValidosYNoSeRepiten() {
        Set<String> usados = new HashSet<>();
        String a = ExcelService.nombreHoja("Ocupación por tipo de habitación con nombre largo", usados);
        String b = ExcelService.nombreHoja("Ocupación por tipo de habitación con nombre largo", usados);
        assertTrue(a.length() <= 31);
        assertNotEquals(a, b);
        assertFalse(ExcelService.nombreHoja("Ingresos / mes [L]", usados).contains("/"));
    }

    @Test
    void generaUnLibroConResumenYUnaHojaPorTabla() throws Exception {
        Reporte r = new Reporte("ingresos", "Ingresos por mes", "RF-18", "Prueba", LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31));
        r.indicador("Total facturado", "L 5,549.00");
        Grafico g = new Grafico("Total por mes").barra("Noviembre 2026", 5549, "L 5,549.00");
        r.setGrafico(g);
        r.tabla(new Tabla("Ingresos facturados", "Mes", "#Alojamiento", "#Ocupación")
                .fila("Noviembre 2026", "3,600.00", "12.5 %")
                .total("Total", "3,600.00", "12.5 %"));
        r.tabla(new Tabla("Vacía", "Columna"));

        byte[] xlsx = new ExcelService().generar(r, "Óscar Ramón Matute Aguilar");
        try (XSSFWorkbook libro = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            assertEquals(3, libro.getNumberOfSheets());
            assertEquals("Resumen", libro.getSheetName(0));
            Sheet datos = libro.getSheetAt(1);
            assertEquals(CellType.NUMERIC, datos.getRow(2).getCell(1).getCellType());
            assertEquals(3600.0, datos.getRow(2).getCell(1).getNumericCellValue(), 0.001);
            assertEquals(0.125, datos.getRow(2).getCell(2).getNumericCellValue(), 0.0001);
            assertEquals("Total", datos.getRow(3).getCell(0).getStringCellValue());
        }
    }
}
