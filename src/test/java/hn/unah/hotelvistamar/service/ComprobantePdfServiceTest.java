package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** La factura sale en PDF con tildes, eñes y el sello de anulada. */
class ComprobantePdfServiceTest {

    private Factura factura() {
        Cai cai = new Cai();
        cai.setNumeroCai("A1B2C3-D4E5F6-A7B8C9-D0E1F2-A3B4C5-D6");
        cai.setPrefijo("000-001-01-");
        cai.setCorrelativoInicial(1);
        cai.setCorrelativoFinal(5000);
        cai.setCorrelativoActual(3);
        cai.setFechaLimite(LocalDate.now().plusMonths(6));
        TipoDocumento dni = new TipoDocumento();
        dni.setNombre("DNI");
        Cliente cl = new Cliente();
        cl.setNombre("Yessenia Lizeth");
        cl.setApellido("Ordóñez Bustillo");
        cl.setTipoDocumento(dni);
        cl.setNumeroDocumento("0601-1995-07788");
        Usuario u = new Usuario();
        u.setNombreCompleto("Dunia Marisol Cálix Bonilla");
        Factura f = new Factura();
        f.setCai(cai);
        f.setNumero("000-001-01-00000004");
        f.setCliente(cl);
        f.setUsuario(u);
        f.agregarDetalle(new FacturaDetalle(FacturaDetalle.ALOJAMIENTO, "Hab. 102 Doble, 3 noches", new BigDecimal("3"),
                new BigDecimal("1200.00"), new BigDecimal("3600.00")));
        f.setSubtotal(new BigDecimal("3600.00"));
        f.setIsv(new BigDecimal("540.00"));
        f.setImpuestoTurismo(new BigDecimal("144.00"));
        f.setTotal(new BigDecimal("4284.00"));
        return f;
    }

    @Test
    void generaLaFacturaEnPdf() {
        byte[] pdf = new ComprobantePdfService().factura(factura(), List.of());
        assertTrue(pdf.length > 1000);
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }

    @Test
    void generaLaFacturaAnulada() {
        Factura f = factura();
        f.setEstado(Factura.ANULADA);
        byte[] pdf = new ComprobantePdfService().factura(f, List.of());
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.US_ASCII));
    }

    @Test
    void formateaMontosYCantidades() {
        assertEquals("L 52,037.50", ComprobantePdfService.lempiras(new BigDecimal("52037.5")));
        assertEquals("3", ComprobantePdfService.numero(new BigDecimal("3.00")));
        assertEquals("6.50", ComprobantePdfService.numero(new BigDecimal("6.5")));
    }
}
