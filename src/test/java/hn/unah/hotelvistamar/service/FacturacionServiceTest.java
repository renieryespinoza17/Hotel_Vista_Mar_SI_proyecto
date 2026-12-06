package hn.unah.hotelvistamar.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** RF-11 y RNF-15: impuestos de la factura con dos decimales y redondeo comercial. */
class FacturacionServiceTest {

    @Test
    void elIsvEsEl15PorCientoDelSubtotal() {
        assertEquals(new BigDecimal("705.00"), FacturacionService.isv(new BigDecimal("4700.00")));
    }

    @Test
    void elImpuestoDeTurismoEsEl4PorCientoDelAlojamiento() {
        assertEquals(new BigDecimal("144.00"), FacturacionService.turismo(new BigDecimal("3600.00")));
    }

    @Test
    void losImpuestosSeRedondeanADosDecimalesHaciaArribaEnLaMitad() {
        // 0.10 × 15 % = 0.015 → 0.02 (HALF_UP)
        assertEquals(new BigDecimal("0.02"), FacturacionService.isv(new BigDecimal("0.10")));
        // 12.35 × 4 % = 0.494 → 0.49
        assertEquals(new BigDecimal("0.49"), FacturacionService.turismo(new BigDecimal("12.35")));
    }

    @Test
    void laFacturaDePruebaDelScriptCuadra() {
        // factura 000-001-01-00000003: subtotal 4,700 · ISV 705 · turismo 144 (sobre 3,600 de alojamiento) · total 5,549
        BigDecimal subtotal = new BigDecimal("4700.00");
        BigDecimal total = subtotal.add(FacturacionService.isv(subtotal)).add(FacturacionService.turismo(new BigDecimal("3600.00")));
        assertEquals(new BigDecimal("5549.00"), total);
    }
}
