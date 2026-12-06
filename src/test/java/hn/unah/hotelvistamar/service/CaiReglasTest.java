package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.model.Cai;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Reglas del CAI del SAR: formato, inmutabilidad y elección del CAI para facturar. */
class CaiReglasTest {

    private static Cai cai(int id, int actual, int fin, LocalDate limite, boolean activo) {
        Cai c = new Cai();
        c.setId(id);
        c.setNumeroCai("3A7F21-9C04B2-E1D58A-6F3B90-7C2E41-5D");
        c.setPrefijo("000-001-01-");
        c.setCorrelativoInicial(1);
        c.setCorrelativoFinal(fin);
        c.setCorrelativoActual(actual);
        c.setFechaLimite(limite);
        c.setActivo(activo);
        return c;
    }

    @Test
    void formateaElCodigoEnBloquesDeSeis() {
        assertEquals("3A7F21-9C04B2-E1D58A-6F3B90-7C2E41-5D", CatalogoService.formatearCodigoCai("3a7f219c04b2e1d58a6f3b907c2e415d"));
        assertEquals("3A7F21-9C04B2-E1D58A-6F3B90-7C2E41-5D", CatalogoService.formatearCodigoCai(" 3A7F21 9C04B2-E1D58A-6F3B90-7C2E41-5D "));
    }

    @Test
    void elPrefijoSeGuardaConGuionFinal() {
        assertEquals("000-001-01-", CatalogoService.normalizarPrefijo("000-001-01"));
        assertEquals("000-001-01-", CatalogoService.normalizarPrefijo("000-001-01-"));
    }

    @Test
    void soloSeEditaSiNoTieneFacturas() {
        LocalDate futuro = LocalDate.now().plusMonths(6);
        assertTrue(cai(1, 0, 5000, futuro, true).isEditable());
        Cai usado = cai(1, 3, 5000, futuro, true);
        assertFalse(usado.isEditable());
        assertEquals(3, usado.getUsados());
        assertEquals(5000, usado.getAutorizados());
        assertEquals("000-001-01", usado.getPuntoEmision());
    }

    @Test
    void facturaConElCaiVigenteQueVencePrimero() {
        Cai vencido = cai(1, 10, 5000, LocalDate.now().minusDays(1), true);
        Cai lejano = cai(2, 0, 5000, LocalDate.now().plusYears(1), true);
        Cai cercano = cai(3, 0, 5000, LocalDate.now().plusMonths(2), true);
        assertEquals(3, FacturacionService.elegirCai(List.of(vencido, lejano, cercano)).getId());
    }

    @Test
    void avisaSiNoHayCaiOSiVencioOSeAgoto() {
        assertThrows(ReglaNegocioException.class, () -> FacturacionService.elegirCai(List.of()));
        ReglaNegocioException vencido = assertThrows(ReglaNegocioException.class,
                () -> FacturacionService.elegirCai(List.of(cai(1, 10, 5000, LocalDate.now().minusDays(1), true))));
        assertTrue(vencido.getMessage().contains("venció"));
        ReglaNegocioException agotado = assertThrows(ReglaNegocioException.class,
                () -> FacturacionService.elegirCai(List.of(cai(1, 5000, 5000, LocalDate.now().plusMonths(1), true))));
        assertTrue(agotado.getMessage().contains("agotó"));
    }
}
