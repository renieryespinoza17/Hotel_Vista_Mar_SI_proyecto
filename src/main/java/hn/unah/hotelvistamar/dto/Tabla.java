package hn.unah.hotelvistamar.dto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Tabla de un reporte: encabezados, filas ya formateadas y fila de totales opcional. */
public class Tabla {

    private final String titulo;
    private final List<String> columnas;
    private final List<Boolean> numericas;
    private final List<List<String>> filas = new ArrayList<>();
    private List<String> total;
    private String nota;

    /** Las columnas que empiezan con "#" se alinean a la derecha (números); el "#" no se muestra. */
    public Tabla(String titulo, String... columnas) {
        this.titulo = titulo;
        this.columnas = new ArrayList<>();
        this.numericas = new ArrayList<>();
        for (String c : columnas) {
            boolean num = c.startsWith("#");
            this.columnas.add(num ? c.substring(1) : c);
            this.numericas.add(num);
        }
    }

    public Tabla fila(String... valores) {
        filas.add(Arrays.asList(valores));
        return this;
    }

    public Tabla total(String... valores) {
        this.total = Arrays.asList(valores);
        return this;
    }

    public Tabla nota(String nota) {
        this.nota = nota;
        return this;
    }

    public boolean isVacia() { return filas.isEmpty(); }

    public String getTitulo() { return titulo; }
    public List<String> getColumnas() { return columnas; }
    public List<Boolean> getNumericas() { return numericas; }
    public List<List<String>> getFilas() { return filas; }
    public List<String> getTotal() { return total; }
    public String getNota() { return nota; }
}
