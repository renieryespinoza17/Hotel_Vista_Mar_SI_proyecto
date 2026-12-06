package hn.unah.hotelvistamar.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import hn.unah.hotelvistamar.dto.Reporte;
import hn.unah.hotelvistamar.dto.Tabla;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Exporta un reporte a PDF con OpenPDF (RF-17 a RF-21, RF-26, RF-29, RF-33).
 * Usa la misma estructura que se ve en pantalla: indicadores y tablas.
 */
@Service
public class PdfService {

    private static final Color OSCURO = new Color(17, 24, 39);
    private static final Color ROJO = new Color(225, 29, 42);
    private static final Color GRIS = new Color(243, 244, 246);
    private static final Color TEXTO_SUAVE = new Color(107, 114, 128);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] generar(Reporte r, String usuario) {
        boolean horizontal = r.getTablas().stream().anyMatch(t -> t.getColumnas().size() > 6);
        Document doc = new Document(horizontal ? PageSize.LETTER.rotate() : PageSize.LETTER, 36, 36, 40, 40);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try {
            PdfWriter writer = PdfWriter.getInstance(doc, salida);
            writer.setPageEvent(new PiePagina(usuario));
            doc.addTitle(r.getTitulo());
            doc.addAuthor("Hotel Vista Mar");
            doc.open();

            Font marca = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, ROJO);
            Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, OSCURO);
            Font suave = FontFactory.getFont(FontFactory.HELVETICA, 9, TEXTO_SUAVE);
            doc.add(new Paragraph("HOTEL VISTA MAR · CHOLUTECA", marca));
            doc.add(new Paragraph(r.getTitulo() + "  (" + r.getRequisito() + ")", titulo));
            Paragraph periodo = new Paragraph("Período: " + r.getDesde().format(FECHA) + " al " + r.getHasta().format(FECHA), suave);
            doc.add(periodo);
            Paragraph desc = new Paragraph(r.getDescripcion(), suave);
            desc.setSpacingAfter(10);
            doc.add(desc);

            if (!r.getIndicadores().isEmpty()) doc.add(indicadores(r.getIndicadores()));
            for (Tabla t : r.getTablas()) agregarTabla(doc, t);
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo generar el PDF: " + e.getMessage(), e);
        } finally {
            if (doc.isOpen()) doc.close();
        }
        return salida.toByteArray();
    }

    private PdfPTable indicadores(List<Reporte.Indicador> lista) {
        PdfPTable t = new PdfPTable(lista.size());
        t.setWidthPercentage(100);
        t.setSpacingAfter(12);
        Font etiqueta = FontFactory.getFont(FontFactory.HELVETICA, 8, TEXTO_SUAVE);
        Font valor = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, OSCURO);
        for (Reporte.Indicador i : lista) {
            PdfPCell c = new PdfPCell();
            c.setBackgroundColor(GRIS);
            c.setBorderColor(Color.WHITE);
            c.setBorderWidth(3);
            c.setPadding(6);
            c.addElement(new Paragraph(i.getEtiqueta(), etiqueta));
            c.addElement(new Paragraph(i.getValor(), valor));
            t.addCell(c);
        }
        return t;
    }

    private void agregarTabla(Document doc, Tabla tabla) throws DocumentException {
        Font tituloTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, OSCURO);
        Font encabezado = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
        Font celda = FontFactory.getFont(FontFactory.HELVETICA, 8, OSCURO);
        Font total = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, OSCURO);
        Font suave = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, TEXTO_SUAVE);

        Paragraph p = new Paragraph(tabla.getTitulo(), tituloTabla);
        p.setSpacingBefore(6);
        p.setSpacingAfter(4);
        doc.add(p);

        int n = tabla.getColumnas().size();
        PdfPTable t = new PdfPTable(n);
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        for (int i = 0; i < n; i++) {
            PdfPCell c = new PdfPCell(new Phrase(tabla.getColumnas().get(i), encabezado));
            c.setBackgroundColor(OSCURO);
            c.setPadding(4);
            c.setHorizontalAlignment(tabla.getNumericas().get(i) ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            t.addCell(c);
        }
        if (tabla.isVacia()) {
            PdfPCell c = new PdfPCell(new Phrase("Sin datos en el período.", suave));
            c.setColspan(n);
            c.setPadding(6);
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            t.addCell(c);
        }
        boolean alterna = false;
        for (List<String> fila : tabla.getFilas()) {
            for (int i = 0; i < n; i++) {
                PdfPCell c = new PdfPCell(new Phrase(i < fila.size() ? fila.get(i) : "", celda));
                c.setPadding(3);
                c.setBorderColor(new Color(229, 231, 235));
                if (alterna) c.setBackgroundColor(new Color(249, 250, 251));
                c.setHorizontalAlignment(tabla.getNumericas().get(i) ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
                t.addCell(c);
            }
            alterna = !alterna;
        }
        if (tabla.getTotal() != null && !tabla.isVacia()) {
            for (int i = 0; i < n; i++) {
                PdfPCell c = new PdfPCell(new Phrase(i < tabla.getTotal().size() ? tabla.getTotal().get(i) : "", total));
                c.setPadding(4);
                c.setBackgroundColor(GRIS);
                c.setHorizontalAlignment(tabla.getNumericas().get(i) ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
                t.addCell(c);
            }
        }
        doc.add(t);
        if (tabla.getNota() != null) {
            Paragraph nota = new Paragraph(tabla.getNota(), suave);
            nota.setSpacingBefore(2);
            doc.add(nota);
        }
    }

    /** Pie de cada página: quién lo generó, cuándo y número de página. */
    private static class PiePagina extends PdfPageEventHelper {
        private final String usuario;
        private final String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

        PiePagina(String usuario) {
            this.usuario = usuario;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Font f = FontFactory.getFont(FontFactory.HELVETICA, 7, TEXTO_SUAVE);
            Phrase izquierda = new Phrase("Generado por " + usuario + " el " + fecha + " · Sistema de Gestión de Reservaciones Hotel Vista Mar", f);
            Phrase derecha = new Phrase("Página " + writer.getPageNumber(), f);
            float y = document.bottom() - 20;
            com.lowagie.text.pdf.ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT, izquierda, document.left(), y, 0);
            com.lowagie.text.pdf.ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT, derecha, document.right(), y, 0);
        }
    }
}
