package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.Grafico;
import hn.unah.hotelvistamar.dto.Reporte;
import hn.unah.hotelvistamar.dto.Tabla;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Exporta un reporte del gerente a Excel (.xlsx) con Apache POI (RF-17 a RF-21, RF-26, RF-29, RF-33).
 *  - Hoja "Resumen": título, período, indicadores y los datos del gráfico.
 *  - Una hoja por cada tabla, con encabezado fijo, filtros y totales.
 * Los montos y porcentajes se guardan como números (no como texto), para que el gerente pueda sumar o graficar en Excel.
 */
@Service
public class ExcelService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Pattern MONTO = Pattern.compile("^(L\\s*)?(-?[0-9][0-9,]*)(\\.([0-9]+))?$");
    private static final Pattern PORCENTAJE = Pattern.compile("^(-?[0-9]+(\\.[0-9]+)?)\\s*%$");

    public byte[] generar(Reporte r, String usuario) {
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Estilos e = new Estilos(libro);
            resumen(libro, e, r, usuario);
            Set<String> nombres = new HashSet<>();
            nombres.add("Resumen");
            for (Tabla t : r.getTablas()) hojaTabla(libro, e, t, nombreHoja(t.getTitulo(), nombres));
            libro.setActiveSheet(0);
            libro.getProperties().getCoreProperties().setTitle(r.getTitulo());
            libro.getProperties().getCoreProperties().setCreator("Hotel Vista Mar");
            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo generar el archivo de Excel: " + ex.getMessage(), ex);
        }
    }

    // =================================================================== hoja de resumen

    private void resumen(XSSFWorkbook libro, Estilos e, Reporte r, String usuario) {
        Sheet h = libro.createSheet("Resumen");
        int fila = 0;
        celda(h, fila++, 0, "HOTEL VISTA MAR · CHOLUTECA", e.marca);
        celda(h, fila++, 0, r.getTitulo() + " (" + r.getRequisito() + ")", e.titulo);
        celda(h, fila++, 0, "Período: " + r.getDesde().format(FECHA) + " al " + r.getHasta().format(FECHA), e.suave);
        celda(h, fila++, 0, "Generado por " + usuario + " el " + LocalDateTime.now().format(FECHA_HORA), e.suave);
        celda(h, fila++, 0, r.getDescripcion(), e.suave);
        fila++;

        if (!r.getIndicadores().isEmpty()) {
            celda(h, fila, 0, "Indicador", e.encabezado);
            celda(h, fila++, 1, "Valor", e.encabezadoDerecha);
            for (Reporte.Indicador i : r.getIndicadores()) {
                celda(h, fila, 0, i.getEtiqueta(), e.texto);
                valor(h.getRow(fila).createCell(1), i.getValor(), true, e, false);
                fila++;
            }
            fila++;
        }

        Grafico g = r.getGrafico();
        if (g != null && !g.getBarras().isEmpty()) {
            celda(h, fila++, 0, g.getTitulo(), e.subtitulo);
            celda(h, fila, 0, "Concepto", e.encabezado);
            celda(h, fila++, 1, "Valor", e.encabezadoDerecha);
            for (Grafico.Barra b : g.getBarras()) {
                celda(h, fila, 0, b.getEtiqueta(), e.texto);
                valor(h.getRow(fila).createCell(1), b.getTexto(), true, e, false);
                fila++;
            }
            fila++;
        }

        celda(h, fila++, 0, "Detalle en las hojas:", e.subtitulo);
        for (Tabla t : r.getTablas()) celda(h, fila++, 0, "• " + t.getTitulo(), e.texto);

        h.setColumnWidth(0, 48 * 256);
        h.setColumnWidth(1, 24 * 256);
    }

    // =================================================================== una hoja por tabla

    private void hojaTabla(XSSFWorkbook libro, Estilos e, Tabla t, String nombre) {
        Sheet h = libro.createSheet(nombre);
        int n = t.getColumnas().size();
        int[] ancho = new int[n];
        int fila = 0;

        celda(h, fila++, 0, t.getTitulo(), e.subtitulo);
        int filaEncabezado = fila;
        Row enc = h.createRow(fila++);
        for (int c = 0; c < n; c++) {
            Cell cell = enc.createCell(c);
            cell.setCellValue(t.getColumnas().get(c));
            cell.setCellStyle(t.getNumericas().get(c) ? e.encabezadoDerecha : e.encabezado);
            ancho[c] = Math.max(ancho[c], t.getColumnas().get(c).length());
        }

        if (t.isVacia()) {
            celda(h, fila++, 0, "Sin datos en el período.", e.suave);
        }
        for (List<String> datos : t.getFilas()) {
            Row row = h.createRow(fila++);
            for (int c = 0; c < n; c++) {
                String v = c < datos.size() ? datos.get(c) : "";
                valor(row.createCell(c), v, t.getNumericas().get(c), e, false);
                ancho[c] = Math.max(ancho[c], v == null ? 0 : v.length());
            }
        }
        int ultimaFilaDatos = fila - 1;

        if (t.getTotal() != null && !t.isVacia()) {
            Row row = h.createRow(fila++);
            for (int c = 0; c < n; c++) {
                String v = c < t.getTotal().size() ? t.getTotal().get(c) : "";
                valor(row.createCell(c), v, t.getNumericas().get(c), e, true);
                ancho[c] = Math.max(ancho[c], v == null ? 0 : v.length());
            }
        }
        if (t.getNota() != null) {
            fila++;
            celda(h, fila, 0, t.getNota(), e.suave);
        }

        for (int c = 0; c < n; c++) h.setColumnWidth(c, Math.min(60, Math.max(10, ancho[c] + 3)) * 256);
        h.createFreezePane(0, filaEncabezado + 1);
        if (!t.isVacia() && n > 1) h.setAutoFilter(new CellRangeAddress(filaEncabezado, ultimaFilaDatos, 0, n - 1));
    }

    // =================================================================== valores

    /** Convierte "L 1,234.50", "1,234", "45.0 %" en números de Excel; lo demás queda como texto. */
    static Object interpretar(String v) {
        if (v == null) return "";
        String s = v.trim();
        Matcher p = PORCENTAJE.matcher(s);
        if (p.matches()) return new Porcentaje(Double.parseDouble(p.group(1)) / 100.0);
        Matcher m = MONTO.matcher(s);
        if (m.matches() && !s.equals("-")) {
            double numero = Double.parseDouble(m.group(2).replace(",", "") + (m.group(4) == null ? "" : "." + m.group(4)));
            return m.group(4) == null && m.group(1) == null ? (Object) Long.valueOf((long) numero) : (Object) Double.valueOf(numero);
        }
        return s;
    }

    record Porcentaje(double valor) {
    }

    private void valor(Cell cell, String v, boolean numerica, Estilos e, boolean total) {
        Object x = numerica ? interpretar(v) : (v == null ? "" : v);
        if (x instanceof Porcentaje pct) {
            cell.setCellValue(pct.valor());
            cell.setCellStyle(total ? e.porcentajeTotal : e.porcentaje);
        } else if (x instanceof Double d) {
            cell.setCellValue(d);
            cell.setCellStyle(total ? e.montoTotal : e.monto);
        } else if (x instanceof Long l) {
            cell.setCellValue(l);
            cell.setCellStyle(total ? e.enteroTotal : e.entero);
        } else {
            cell.setCellValue(String.valueOf(x));
            cell.setCellStyle(total ? e.textoTotal : (numerica ? e.textoDerecha : e.texto));
        }
    }

    private static void celda(Sheet h, int fila, int col, String texto, CellStyle estilo) {
        Row row = h.getRow(fila) != null ? h.getRow(fila) : h.createRow(fila);
        Cell c = row.createCell(col);
        c.setCellValue(texto == null ? "" : texto);
        c.setCellStyle(estilo);
    }

    /** Nombre de hoja válido para Excel: máximo 31 caracteres, sin símbolos prohibidos y sin repetir. */
    static String nombreHoja(String titulo, Set<String> usados) {
        String base = WorkbookUtil.createSafeSheetName(titulo == null || titulo.isBlank() ? "Tabla" : titulo, '-');
        if (base.length() > 28) base = base.substring(0, 28).trim();
        String nombre = base;
        int i = 2;
        while (!usados.add(nombre.toLowerCase())) nombre = base + " " + i++;
        return nombre;
    }

    // =================================================================== estilos

    private static class Estilos {
        final CellStyle marca, titulo, subtitulo, suave, texto, textoDerecha, textoTotal;
        final CellStyle encabezado, encabezadoDerecha;
        final CellStyle monto, montoTotal, entero, enteroTotal, porcentaje, porcentajeTotal;

        Estilos(XSSFWorkbook libro) {
            XSSFColor oscuro = new XSSFColor(new byte[]{(byte) 17, (byte) 24, (byte) 39}, null);
            XSSFColor rojo = new XSSFColor(new byte[]{(byte) 225, (byte) 29, (byte) 42}, null);
            XSSFColor gris = new XSSFColor(new byte[]{(byte) 243, (byte) 244, (byte) 246}, null);
            XSSFColor suaveColor = new XSSFColor(new byte[]{(byte) 107, (byte) 114, (byte) 128}, null);
            DataFormat formato = libro.createDataFormat();

            marca = estilo(libro, fuente(libro, true, 10, rojo, false));
            titulo = estilo(libro, fuente(libro, true, 16, oscuro, false));
            subtitulo = estilo(libro, fuente(libro, true, 12, oscuro, false));
            suave = estilo(libro, fuente(libro, false, 9, suaveColor, true));
            texto = estilo(libro, fuente(libro, false, 10, oscuro, false));
            textoDerecha = estilo(libro, fuente(libro, false, 10, oscuro, false));
            textoDerecha.setAlignment(HorizontalAlignment.RIGHT);

            XSSFFont blanca = fuente(libro, true, 10, new XSSFColor(new byte[]{(byte) 255, (byte) 255, (byte) 255}, null), false);
            encabezado = estilo(libro, blanca);
            ((XSSFCellStyle) encabezado).setFillForegroundColor(oscuro);
            encabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            encabezadoDerecha = libro.createCellStyle();
            encabezadoDerecha.cloneStyleFrom(encabezado);
            encabezadoDerecha.setAlignment(HorizontalAlignment.RIGHT);

            XSSFFont normal = fuente(libro, false, 10, oscuro, false);
            XSSFFont negrita = fuente(libro, true, 10, oscuro, false);
            monto = numero(libro, normal, formato.getFormat("#,##0.00"), null);
            entero = numero(libro, normal, formato.getFormat("#,##0"), null);
            porcentaje = numero(libro, normal, formato.getFormat("0.0%"), null);
            montoTotal = numero(libro, negrita, formato.getFormat("#,##0.00"), gris);
            enteroTotal = numero(libro, negrita, formato.getFormat("#,##0"), gris);
            porcentajeTotal = numero(libro, negrita, formato.getFormat("0.0%"), gris);
            textoTotal = estilo(libro, negrita);
            ((XSSFCellStyle) textoTotal).setFillForegroundColor(gris);
            textoTotal.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }

        private static XSSFFont fuente(XSSFWorkbook libro, boolean negrita, int puntos, XSSFColor color, boolean cursiva) {
            XSSFFont f = libro.createFont();
            f.setFontName("Calibri");
            f.setBold(negrita);
            f.setItalic(cursiva);
            f.setFontHeightInPoints((short) puntos);
            f.setColor(color);
            return f;
        }

        private static CellStyle estilo(XSSFWorkbook libro, Font f) {
            CellStyle s = libro.createCellStyle();
            s.setFont(f);
            s.setVerticalAlignment(VerticalAlignment.CENTER);
            return s;
        }

        private static CellStyle numero(XSSFWorkbook libro, Font f, short formato, XSSFColor fondo) {
            CellStyle s = estilo(libro, f);
            s.setDataFormat(formato);
            s.setAlignment(HorizontalAlignment.RIGHT);
            if (fondo != null) {
                ((XSSFCellStyle) s).setFillForegroundColor(fondo);
                s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            }
            return s;
        }
    }
}
