package hn.unah.hotelvistamar.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Total de la factura escrito en letras. */
class NumeroALetrasTest {

    private static String letras(String monto) {
        return NumeroALetras.lempiras(new BigDecimal(monto));
    }

    @Test
    void escribeLosTotalesDeLasFacturasDePrueba() {
        assertEquals("CINCO MIL QUINIENTOS CUARENTA Y NUEVE LEMPIRAS CON 00/100", letras("5549.00"));
        assertEquals("CINCUENTA Y DOS MIL TREINTA Y SIETE LEMPIRAS CON 50/100", letras("52037.50"));
        assertEquals("SEIS MIL TREINTA Y SIETE LEMPIRAS CON 50/100", letras("6037.50"));
    }

    @Test
    void casosEspeciales() {
        assertEquals("CERO LEMPIRAS CON 00/100", letras("0"));
        assertEquals("UN LEMPIRA CON 00/100", letras("1"));
        assertEquals("VEINTIÚN LEMPIRAS CON 05/100", letras("21.05"));
        assertEquals("CIEN LEMPIRAS CON 00/100", letras("100"));
        assertEquals("CIENTO UN MIL LEMPIRAS CON 00/100", letras("101000"));
        assertEquals("UN MILLÓN DE LEMPIRAS CON 00/100", letras("1000000"));
        assertEquals("DOS MILLONES QUINIENTOS MIL LEMPIRAS CON 99/100", letras("2500000.99"));
    }
}
