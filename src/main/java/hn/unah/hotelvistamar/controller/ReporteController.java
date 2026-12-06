package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.Reporte;
import hn.unah.hotelvistamar.service.BitacoraService;
import hn.unah.hotelvistamar.service.ExcelService;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import hn.unah.hotelvistamar.service.ReporteService;
import hn.unah.hotelvistamar.service.SesionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/** Reportes del gerente con exportación a Excel. Solo el Administrador (RNF-02). */
@Controller
@RequestMapping("/reportes")
public class ReporteController {

    private final ReporteService reportes;
    private final ExcelService excel;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public ReporteController(ReporteService reportes, ExcelService excel, BitacoraService bitacora, SesionService sesion) {
        this.reportes = reportes;
        this.excel = excel;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    @GetMapping
    public String indice(Model model) {
        model.addAttribute("catalogo", ReporteService.CATALOGO);
        model.addAttribute("iconos", java.util.Map.of("ocupacion", "bi-door-open", "ingresos", "bi-cash-stack",
                "eventos", "bi-balloon", "servicios", "bi-cup-hot", "mantenimiento", "bi-tools",
                "caja", "bi-safe", "canales", "bi-diagram-3"));
        return "reportes/indice";
    }

    @GetMapping("/{codigo}")
    public String ver(@PathVariable String codigo,
                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                      Model model) {
        if (!ReporteService.CATALOGO.containsKey(codigo)) throw new ReglaNegocioException("El reporte \"" + codigo + "\" no existe.");
        LocalDate d = desde != null ? desde : ReporteService.desdePorDefecto();
        LocalDate h = hasta != null ? hasta : ReporteService.hastaPorDefecto();
        model.addAttribute("catalogo", ReporteService.CATALOGO);
        model.addAttribute("codigo", codigo);
        model.addAttribute("desde", d);
        model.addAttribute("hasta", h);
        LocalDate hoy = LocalDate.now();
        model.addAttribute("mesInicio", hoy.withDayOfMonth(1));
        model.addAttribute("mesFin", hoy.withDayOfMonth(hoy.lengthOfMonth()));
        model.addAttribute("seisInicio", ReporteService.desdePorDefecto());
        model.addAttribute("anioInicio", hoy.withDayOfYear(1));
        model.addAttribute("anioFin", hoy.withDayOfYear(hoy.lengthOfYear()));
        try {
            model.addAttribute("reporte", reportes.generar(codigo, d, h));
        } catch (ReglaNegocioException e) {
            model.addAttribute("errorRango", e.getMessage());
        }
        return "reportes/ver";
    }

    @GetMapping("/{codigo}/excel")
    public ResponseEntity<byte[]> excel(@PathVariable String codigo,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        Reporte r = reportes.generar(codigo, desde, hasta);
        byte[] archivo = excel.generar(r, sesion.usuarioActual().getNombreCompleto());
        bitacora.registrar(sesion.idUsuarioActual(), "EXPORTAR_EXCEL", null, null, r.getTitulo() + " " + desde + " a " + hasta);
        return Descargas.excel(archivo, "reporte-" + codigo + "-" + desde + "-a-" + hasta + ".xlsx");
    }
}
