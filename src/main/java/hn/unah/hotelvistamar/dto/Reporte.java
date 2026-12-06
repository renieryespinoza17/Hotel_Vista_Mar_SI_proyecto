package hn.unah.hotelvistamar.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Resultado de un reporte del gerente. La misma estructura se muestra en pantalla y se exporta a PDF,
 * así los dos formatos siempre traen los mismos datos.
 */
public class Reporte {

    private final String codigo;
    private final String titulo;
    /** Requerimiento que cubre (solo para la documentación; no se muestra en pantalla). */
    private final String requisito;
    private final String descripcion;
    private final LocalDate desde;
    private final LocalDate hasta;
    private final List<Indicador> indicadores = new ArrayList<>();
    private final List<Tabla> tablas = new ArrayList<>();
    private Grafico grafico;

    public Reporte(String codigo, String titulo, String requisito, String descripcion, LocalDate desde, LocalDate hasta) {
        this.codigo = codigo;
        this.titulo = titulo;
        this.requisito = requisito;
        this.descripcion = descripcion;
        this.desde = desde;
        this.hasta = hasta;
    }

    public Reporte indicador(String etiqueta, String valor) {
        indicadores.add(new Indicador(etiqueta, valor));
        return this;
    }

    public Reporte tabla(Tabla t) {
        tablas.add(t);
        return this;
    }

    public void setGrafico(Grafico grafico) { this.grafico = grafico; }

    public String getCodigo() { return codigo; }
    public String getTitulo() { return titulo; }
    public String getRequisito() { return requisito; }
    public String getDescripcion() { return descripcion; }
    public LocalDate getDesde() { return desde; }
    public LocalDate getHasta() { return hasta; }
    public List<Indicador> getIndicadores() { return indicadores; }
    public List<Tabla> getTablas() { return tablas; }
    public Grafico getGrafico() { return grafico; }

    /** Dato destacado arriba del reporte (por ejemplo, "Ocupación promedio: 62.5 %"). */
    public static class Indicador {
        private final String etiqueta;
        private final String valor;

        public Indicador(String etiqueta, String valor) {
            this.etiqueta = etiqueta;
            this.valor = valor;
        }

        public String getEtiqueta() { return etiqueta; }
        public String getValor() { return valor; }
    }
}
