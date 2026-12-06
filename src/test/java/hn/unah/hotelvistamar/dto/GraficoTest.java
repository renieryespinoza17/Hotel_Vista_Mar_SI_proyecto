package hn.unah.hotelvistamar.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GraficoTest {

    @Test
    void laBarraMayorOcupaTodoElAncho() {
        Grafico g = new Grafico("Prueba").barra("A", 50, "50").barra("B", 200, "200").barra("C", 0, "0");
        assertEquals(25.0, g.ancho(g.getBarras().get(0)));
        assertEquals(100.0, g.ancho(g.getBarras().get(1)));
        assertEquals(1.0, g.ancho(g.getBarras().get(2)));
    }

    @Test
    void lasColumnasConNumeralSeAlineanALaDerecha() {
        Tabla t = new Tabla("T", "Mes", "#Total");
        assertEquals("Total", t.getColumnas().get(1));
        assertEquals(true, t.getNumericas().get(1));
        assertEquals(false, t.getNumericas().get(0));
    }
}
