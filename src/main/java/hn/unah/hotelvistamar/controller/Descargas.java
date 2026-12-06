package hn.unah.hotelvistamar.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Respuestas para descargar archivos: reportes en Excel y facturas o comprobantes en PDF. */
final class Descargas {

    static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private Descargas() {
    }

    /** Excel: se descarga como archivo. */
    static ResponseEntity<byte[]> excel(byte[] archivo, String nombre) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(XLSX);
        h.setContentDisposition(ContentDisposition.attachment().filename(nombre).build());
        return ResponseEntity.ok().headers(h).body(archivo);
    }

    /** PDF: se abre en el navegador, desde donde se puede imprimir o guardar. */
    static ResponseEntity<byte[]> pdf(byte[] archivo, String nombre) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_PDF);
        h.setContentDisposition(ContentDisposition.inline().filename(nombre).build());
        return ResponseEntity.ok().headers(h).body(archivo);
    }
}
