package hn.unah.hotelvistamar.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import hn.unah.hotelvistamar.dto.ResumenTurno;
import hn.unah.hotelvistamar.model.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Documentos que se entregan al cliente o se archivan, en PDF (OpenPDF):
 *  - factura con los datos del CAI y el total en letras (RF-11, RF-30);
 *  - comprobante de reservación de salón (RF-15);
 *  - comprobante de cierre de caja con el arqueo (RF-28).
 */
@Service
public class ComprobantePdfService {

    private static final Color OSCURO = new Color(17, 24, 39);
    private static final Color ROJO = new Color(225, 29, 42);
    private static final Color GRIS = new Color(243, 244, 246);
    private static final Color BORDE = new Color(229, 231, 235);
    private static final Color SUAVE = new Color(107, 114, 128);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Font fMarca = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, OSCURO);
    private final Font fRojo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, ROJO);
    private final Font fTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, OSCURO);
    private final Font fNormal = FontFactory.getFont(FontFactory.HELVETICA, 9, OSCURO);
    private final Font fNegrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, OSCURO);
    private final Font fSuave = FontFactory.getFont(FontFactory.HELVETICA, 8, SUAVE);
    private final Font fBlanca = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
    private final Font fTotal = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, OSCURO);

    // =================================================================== factura

    public byte[] factura(Factura f, List<Pago> pagos) {
        return documento(f.isAnulada() ? "ANULADA" : null, doc -> {
            encabezado(doc, "FACTURA", f.getNumero(), f.getFechaEmision() == null ? "" : f.getFechaEmision().format(FECHA_HORA));

            PdfPTable cai = new PdfPTable(1);
            cai.setWidthPercentage(100);
            cai.setSpacingAfter(8);
            PdfPCell c = celdaCaja();
            c.addElement(new Phrase("CAI: " + f.getCai().getNumeroCai(), fNegrita));
            c.addElement(new Phrase("Rango autorizado: " + f.getCai().rango(), fNormal));
            c.addElement(new Phrase("Fecha límite de emisión: " + f.getCai().getFechaLimite().format(FECHA), fNormal));
            cai.addCell(c);
            doc.add(cai);

            Cliente cl = f.getCliente();
            PdfPTable datos = new PdfPTable(new float[]{60, 40});
            datos.setWidthPercentage(100);
            datos.setSpacingAfter(10);
            PdfPCell izq = sinBorde();
            izq.addElement(linea("Cliente: ", cl.getNombreCompleto()));
            izq.addElement(linea(cl.getTipoDocumento().getNombre() + ": ", cl.getNumeroDocumento()));
            if (cl.getRtn() != null) izq.addElement(linea("RTN: ", cl.getRtn()));
            PdfPCell der = sinBorde();
            der.addElement(linea("Tipo: ", f.getTipo()));
            if (f.getReservacion() != null) der.addElement(linea("Reservación: ", f.getReservacion().getCodigo()));
            if (f.getReservacionSalon() != null) der.addElement(linea("Evento: ", f.getReservacionSalon().getCodigo()));
            der.addElement(linea("Atendió: ", f.getUsuario().getNombreCompleto()));
            datos.addCell(izq);
            datos.addCell(der);
            doc.add(datos);

            PdfPTable t = new PdfPTable(new float[]{52, 12, 18, 18});
            t.setWidthPercentage(100);
            t.setHeaderRows(1);
            encabezados(t, new String[]{"Concepto", "Cant.", "Precio", "Subtotal"}, new boolean[]{false, true, true, true});
            for (FacturaDetalle d : f.getDetalles()) {
                t.addCell(dato(d.getConcepto(), false));
                t.addCell(dato(numero(d.getCantidad()), true));
                t.addCell(dato(lempiras(d.getPrecioUnitario()), true));
                t.addCell(dato(lempiras(d.getSubtotal()), true));
            }
            doc.add(t);

            PdfPTable tot = new PdfPTable(new float[]{70, 30});
            tot.setWidthPercentage(100);
            tot.setSpacingBefore(4);
            filaTotal(tot, "Subtotal", lempiras(f.getSubtotal()), false);
            filaTotal(tot, "ISV 15 %", lempiras(f.getIsv()), false);
            filaTotal(tot, "Impuesto sobre servicios turísticos 4 %", lempiras(f.getImpuestoTurismo()), false);
            filaTotal(tot, "TOTAL", lempiras(f.getTotal()), true);
            doc.add(tot);

            Paragraph letras = new Paragraph("Son: " + NumeroALetras.lempiras(f.getTotal()), fNegrita);
            letras.setSpacingBefore(6);
            doc.add(letras);

            if (!pagos.isEmpty()) {
                StringBuilder sb = new StringBuilder("Pagos: ");
                for (int i = 0; i < pagos.size(); i++) {
                    Pago p = pagos.get(i);
                    sb.append(p.getTipo()).append(" ").append(p.getMetodo().getNombre()).append(" ").append(lempiras(p.getMonto()));
                    if (p.getReferencia() != null) sb.append(" (ref. ").append(p.getReferencia()).append(")");
                    if (i < pagos.size() - 1) sb.append(" · ");
                }
                Paragraph pp = new Paragraph(sb.toString(), fNormal);
                pp.setSpacingBefore(4);
                doc.add(pp);
            }
            Paragraph pie = new Paragraph("La factura es beneficio de todos. Exíjala.", fSuave);
            pie.setAlignment(Element.ALIGN_CENTER);
            pie.setSpacingBefore(18);
            doc.add(pie);
            Paragraph original = new Paragraph("Original: cliente · Copia: obligado tributario emisor", fSuave);
            original.setAlignment(Element.ALIGN_CENTER);
            doc.add(original);
        });
    }

    // =================================================================== comprobante de evento

    public byte[] comprobanteEvento(ReservacionSalon r, List<Factura> facturas, Cancelacion cancelacion,
                                    BigDecimal isv, BigDecimal total) {
        return documento(cancelacion != null ? "CANCELADO" : null, doc -> {
            encabezado(doc, "COMPROBANTE DE RESERVACIÓN", r.getCodigo(), "Estado: " + r.getEstado().getNombre());

            PdfPTable datos = new PdfPTable(new float[]{50, 50});
            datos.setWidthPercentage(100);
            datos.setSpacingAfter(10);
            PdfPCell izq = sinBorde();
            izq.addElement(linea("Cliente: ", r.getCliente().getNombreCompleto()));
            izq.addElement(linea(r.getCliente().getTipoDocumento().getNombre() + ": ", r.getCliente().getNumeroDocumento()));
            izq.addElement(linea("Teléfono: ", r.getCliente().getTelefono()));
            PdfPCell der = sinBorde();
            der.addElement(linea("Salón: ", r.getSalon().getNombre()));
            der.addElement(linea("Fecha: ", r.getFechaEvento().format(FECHA) + ", de " + r.getHoraInicio() + " a " + r.getHoraFin()));
            der.addElement(linea("Evento: ", r.getTipoEvento().getNombre() + " · " + r.getNumInvitados() + " invitados"));
            datos.addCell(izq);
            datos.addCell(der);
            doc.add(datos);

            PdfPTable t = new PdfPTable(new float[]{52, 12, 18, 18});
            t.setWidthPercentage(100);
            encabezados(t, new String[]{"Concepto", "Cant.", "Precio", "Subtotal"}, new boolean[]{false, true, true, true});
            t.addCell(dato("Alquiler del salón (" + numero(r.getHoras()) + " h)", false));
            t.addCell(dato(numero(r.getHoras()), true));
            t.addCell(dato(lempiras(r.getPrecioHora()), true));
            t.addCell(dato(lempiras(r.getSubtotalSalon()), true));
            for (ReservacionSalonServicio s : r.getServicios()) {
                t.addCell(dato(s.getServicio().getNombre(), false));
                t.addCell(dato(numero(s.getCantidad()), true));
                t.addCell(dato(lempiras(s.getPrecioUnitario()), true));
                t.addCell(dato(lempiras(s.getSubtotal()), true));
            }
            doc.add(t);

            PdfPTable tot = new PdfPTable(new float[]{70, 30});
            tot.setWidthPercentage(100);
            tot.setSpacingBefore(4);
            filaTotal(tot, "Subtotal", lempiras(r.getSubtotalEvento()), false);
            filaTotal(tot, "ISV 15 %", lempiras(isv), false);
            filaTotal(tot, "TOTAL DEL EVENTO", lempiras(total), true);
            filaTotal(tot, "Anticipo requerido (50 %, sin ISV)", lempiras(r.getAnticipoRequerido()), false);
            doc.add(tot);

            if (!facturas.isEmpty()) {
                StringBuilder sb = new StringBuilder("Pagos facturados: ");
                for (int i = 0; i < facturas.size(); i++) {
                    Factura f = facturas.get(i);
                    sb.append(f.getTipo()).append(" ").append(f.getNumero()).append(" ").append(lempiras(f.getTotal()));
                    if (f.isAnulada()) sb.append(" (anulada)");
                    if (i < facturas.size() - 1) sb.append(" · ");
                }
                Paragraph p = new Paragraph(sb.toString(), fNormal);
                p.setSpacingBefore(6);
                doc.add(p);
            }
            if (cancelacion != null) {
                Paragraph p = new Paragraph("Cancelado el " + cancelacion.getFechaCancelacion().format(FECHA) + ": reembolso "
                        + lempiras(cancelacion.getMontoReembolso()) + ", retenido " + lempiras(cancelacion.getMontoRetenido()) + ".", fNegrita);
                p.setSpacingBefore(4);
                doc.add(p);
            }
            Paragraph cond = new Paragraph("Condiciones: el evento se confirma al pagar el anticipo del 50 %; el saldo se paga el día del evento. "
                    + "Si se cancela, el reembolso depende de los días de anticipación según la política vigente del hotel.", fSuave);
            cond.setSpacingBefore(10);
            doc.add(cond);
            firmas(doc, "Firma del cliente", "Hotel Vista Mar");
        });
    }

    // =================================================================== comprobante de caja

    public byte[] comprobanteCaja(TurnoCaja t, List<ResumenTurno> resumen, List<Pago> pagos, BigDecimal esperado) {
        return documento(null, doc -> {
            encabezado(doc, "COMPROBANTE DE CIERRE DE CAJA", "Turno #" + t.getId(), "Estado: " + t.getEstado());

            PdfPTable datos = new PdfPTable(new float[]{50, 50});
            datos.setWidthPercentage(100);
            datos.setSpacingAfter(10);
            PdfPCell izq = sinBorde();
            izq.addElement(linea("Recepcionista: ", t.getUsuario().getNombreCompleto()));
            izq.addElement(linea("Apertura: ", t.getFechaApertura() == null ? "" : t.getFechaApertura().format(FECHA_HORA)));
            izq.addElement(linea("Cierre: ", t.getFechaCierre() == null ? "turno abierto" : t.getFechaCierre().format(FECHA_HORA)));
            PdfPCell der = sinBorde();
            der.addElement(linea("Fondo inicial: ", lempiras(t.getMontoInicial())));
            der.addElement(linea("Efectivo esperado: ", lempiras(esperado)));
            if (!t.isAbierto()) {
                der.addElement(linea("Efectivo contado: ", lempiras(t.getEfectivoContado())));
                der.addElement(linea("Diferencia: ", lempiras(t.getDiferencia())));
            }
            datos.addCell(izq);
            datos.addCell(der);
            doc.add(datos);
            if (t.getObservaciones() != null) {
                Paragraph p = new Paragraph("Justificación: " + t.getObservaciones(), fNormal);
                p.setSpacingAfter(8);
                doc.add(p);
            }

            PdfPTable m = new PdfPTable(new float[]{40, 20, 20, 20});
            m.setWidthPercentage(100);
            m.setSpacingAfter(10);
            encabezados(m, new String[]{"Método", "Cobros", "Reembolsos", "Neto"}, new boolean[]{false, true, true, true});
            for (ResumenTurno r : resumen) {
                m.addCell(dato(r.getMetodo(), false));
                m.addCell(dato(lempiras(r.getMontoCobros()), true));
                m.addCell(dato(lempiras(r.getMontoReembolsos()), true));
                m.addCell(dato(lempiras(r.getNeto()), true));
            }
            doc.add(m);

            PdfPTable p = new PdfPTable(new float[]{18, 30, 16, 18, 18});
            p.setWidthPercentage(100);
            p.setHeaderRows(1);
            encabezados(p, new String[]{"Hora", "Factura", "Tipo", "Método", "Monto"}, new boolean[]{false, false, false, false, true});
            if (pagos.isEmpty()) {
                PdfPCell v = dato("Sin movimientos.", false);
                v.setColspan(5);
                p.addCell(v);
            }
            for (Pago x : pagos) {
                p.addCell(dato(x.getFechaPago() == null ? "" : x.getFechaPago().format(FECHA_HORA), false));
                p.addCell(dato(x.getFactura().getNumero(), false));
                p.addCell(dato(x.getTipo(), false));
                p.addCell(dato(x.getMetodo().getNombre(), false));
                p.addCell(dato((Pago.REEMBOLSO.equals(x.getTipo()) ? "- " : "") + lempiras(x.getMonto()), true));
            }
            doc.add(p);
            firmas(doc, "Firma recepcionista", "Firma administración");
        });
    }

    // =================================================================== piezas comunes

    private interface Contenido {
        void escribir(Document doc) throws DocumentException;
    }

    private byte[] documento(String sello, Contenido contenido) {
        Document doc = new Document(PageSize.LETTER, 40, 40, 36, 40);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try {
            PdfWriter writer = PdfWriter.getInstance(doc, salida);
            writer.setPageEvent(new Pie(sello));
            doc.addAuthor("Hotel Vista Mar");
            doc.open();
            contenido.escribir(doc);
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo generar el PDF: " + e.getMessage(), e);
        } finally {
            if (doc.isOpen()) doc.close();
        }
        return salida.toByteArray();
    }

    private void encabezado(Document doc, String tipo, String numero, String detalle) throws DocumentException {
        PdfPTable t = new PdfPTable(new float[]{55, 45});
        t.setWidthPercentage(100);
        t.setSpacingAfter(10);
        PdfPCell izq = sinBorde();
        izq.addElement(new Phrase("HOTEL VISTA MAR", fMarca));
        izq.addElement(new Phrase("Choluteca, Honduras", fNormal));
        izq.addElement(new Phrase("reservaciones@hotelvistamar.hn", fSuave));
        PdfPCell der = sinBorde();
        Paragraph a = new Paragraph(tipo, fRojo);
        a.setAlignment(Element.ALIGN_RIGHT);
        Paragraph b = new Paragraph(numero, fTitulo);
        b.setAlignment(Element.ALIGN_RIGHT);
        Paragraph c = new Paragraph(detalle, fNormal);
        c.setAlignment(Element.ALIGN_RIGHT);
        der.addElement(a);
        der.addElement(b);
        der.addElement(c);
        t.addCell(izq);
        t.addCell(der);
        doc.add(t);
        PdfPTable linea = new PdfPTable(1);
        linea.setWidthPercentage(100);
        linea.setSpacingAfter(10);
        PdfPCell r = new PdfPCell();
        r.setFixedHeight(3);
        r.setBorder(Rectangle.NO_BORDER);
        r.setBackgroundColor(ROJO);
        linea.addCell(r);
        doc.add(linea);
    }

    private void firmas(Document doc, String izquierda, String derecha) throws DocumentException {
        PdfPTable t = new PdfPTable(new float[]{45, 10, 45});
        t.setWidthPercentage(90);
        t.setSpacingBefore(45);
        for (String s : new String[]{izquierda, "", derecha}) {
            PdfPCell c = new PdfPCell(new Phrase(s, fSuave));
            c.setBorder(s.isEmpty() ? Rectangle.NO_BORDER : Rectangle.TOP);
            c.setBorderColor(SUAVE);
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            c.setPaddingTop(4);
            t.addCell(c);
        }
        doc.add(t);
    }

    private Paragraph linea(String etiqueta, String valor) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(etiqueta, fNegrita));
        p.add(new Chunk(valor == null ? "" : valor, fNormal));
        return p;
    }

    private PdfPCell sinBorde() {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        return c;
    }

    private PdfPCell celdaCaja() {
        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(GRIS);
        c.setBorderColor(BORDE);
        c.setPadding(6);
        return c;
    }

    private void encabezados(PdfPTable t, String[] textos, boolean[] derecha) {
        for (int i = 0; i < textos.length; i++) {
            PdfPCell c = new PdfPCell(new Phrase(textos[i], fBlanca));
            c.setBackgroundColor(OSCURO);
            c.setPadding(5);
            c.setBorderColor(OSCURO);
            c.setHorizontalAlignment(derecha[i] ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            t.addCell(c);
        }
    }

    private PdfPCell dato(String texto, boolean derecha) {
        PdfPCell c = new PdfPCell(new Phrase(texto == null ? "" : texto, fNormal));
        c.setPadding(4);
        c.setBorderColor(BORDE);
        c.setHorizontalAlignment(derecha ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        return c;
    }

    private void filaTotal(PdfPTable t, String etiqueta, String valor, boolean destacado) {
        Font f = destacado ? fTotal : fNormal;
        PdfPCell a = new PdfPCell(new Phrase(etiqueta, f));
        PdfPCell b = new PdfPCell(new Phrase(valor, f));
        for (PdfPCell c : new PdfPCell[]{a, b}) {
            c.setBorder(Rectangle.NO_BORDER);
            c.setHorizontalAlignment(Element.ALIGN_RIGHT);
            c.setPadding(3);
            if (destacado) {
                c.setBackgroundColor(GRIS);
                c.setPadding(5);
            }
        }
        t.addCell(a);
        t.addCell(b);
    }

    static String lempiras(BigDecimal v) {
        return "L " + new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(v == null ? BigDecimal.ZERO : v);
    }

    static String numero(BigDecimal v) {
        if (v == null) return "";
        BigDecimal s = v.stripTrailingZeros();
        return s.scale() <= 0 ? s.toPlainString() : v.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    /** Pie de página y, si corresponde, sello grande en diagonal (ANULADA / CANCELADO). */
    private static class Pie extends PdfPageEventHelper {
        private final String sello;
        private final String fecha = LocalDateTime.now().format(FECHA_HORA);

        Pie(String sello) {
            this.sello = sello;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Font f = FontFactory.getFont(FontFactory.HELVETICA, 7, SUAVE);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT,
                    new Phrase("Hotel Vista Mar · documento generado el " + fecha, f), document.left(), document.bottom() - 18, 0);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), f), document.right(), document.bottom() - 18, 0);
            if (sello != null) {
                PdfContentByte debajo = writer.getDirectContentUnder();
                PdfGState transparente = new PdfGState();
                transparente.setFillOpacity(0.15f);
                debajo.saveState();
                debajo.setGState(transparente);
                ColumnText.showTextAligned(debajo, Element.ALIGN_CENTER,
                        new Phrase(sello, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 90, ROJO)),
                        (document.left() + document.right()) / 2, (document.top() + document.bottom()) / 2, 35);
                debajo.restoreState();
            }
        }
    }
}
