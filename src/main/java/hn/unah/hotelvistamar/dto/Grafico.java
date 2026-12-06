package hn.unah.hotelvistamar.dto;

import java.util.ArrayList;
import java.util.List;

/** Gráfico de barras horizontales sencillo (se dibuja con HTML y CSS, sin librerías). */
public class Grafico {

    private final String titulo;
    private final List<Barra> barras = new ArrayList<>();

    public Grafico(String titulo) {
        this.titulo = titulo;
    }

    public Grafico barra(String etiqueta, double valor, String texto) {
        barras.add(new Barra(etiqueta, valor, texto));
        return this;
    }

    public String getTitulo() { return titulo; }
    public List<Barra> getBarras() { return barras; }

    /** Ancho de cada barra en porcentaje respecto a la mayor. */
    public double ancho(Barra b) {
        double max = barras.stream().mapToDouble(Barra::getValor).max().orElse(0);
        return max <= 0 ? 0 : Math.max(1, Math.round(1000 * b.getValor() / max) / 10.0);
    }

    public static class Barra {
        private final String etiqueta;
        private final double valor;
        private final String texto;

        public Barra(String etiqueta, double valor, String texto) {
            this.etiqueta = etiqueta;
            this.valor = valor;
            this.texto = texto;
        }

        public String getEtiqueta() { return etiqueta; }
        public double getValor() { return valor; }
        public String getTexto() { return texto; }
    }
}
