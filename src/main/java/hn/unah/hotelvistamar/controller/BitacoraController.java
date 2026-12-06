package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.dto.RegistroBitacora;
import hn.unah.hotelvistamar.dto.Reporte;
import hn.unah.hotelvistamar.dto.Tabla;
import hn.unah.hotelvistamar.repository.UsuarioRepository;
import hn.unah.hotelvistamar.service.BitacoraService;
import hn.unah.hotelvistamar.service.ExcelService;
import hn.unah.hotelvistamar.service.ReglaNegocioException;
import hn.unah.hotelvistamar.service.SesionService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Consulta de la bitácora de auditoría (RF-21). Solo el Administrador. */
@Controller
@RequestMapping("/bitacora")
public class BitacoraController {

    private final BitacoraService bitacora;
    private final UsuarioRepository usuarios;
    private final ExcelService excel;
    private final SesionService sesion;

    public BitacoraController(BitacoraService bitacora, UsuarioRepository usuarios, ExcelService excel, SesionService sesion) {
        this.bitacora = bitacora;
        this.usuarios = usuarios;
        this.excel = excel;
        this.sesion = sesion;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Integer usuario,
                         @RequestParam(required = false) String accion,
                         @RequestParam(required = false) String texto,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(defaultValue = "false") boolean criticas,
                         @RequestParam(defaultValue = "0") int pagina, Model model) {
        LocalDate d = desde != null ? desde : LocalDate.now().minusDays(30);
        LocalDate h = hasta != null ? hasta : LocalDate.now();
        if (h.isBefore(d)) {
            model.addAttribute("error", "La fecha final no puede ser anterior a la inicial.");
            h = d;
        }
        model.addAttribute("registros", bitacora.buscar(usuario, accion, texto, d, h, criticas, pagina));
        model.addAttribute("usuarios", usuarios.findAllByOrderByNombreCompletoAsc());
        java.util.Map<String, String> acciones = new java.util.LinkedHashMap<>();
        for (String codigo : bitacora.acciones()) acciones.put(codigo, RegistroBitacora.textoAccion(codigo));
        model.addAttribute("acciones", acciones);
        model.addAttribute("fUsuario", usuario);
        model.addAttribute("fAccion", accion);
        model.addAttribute("texto", texto);
        model.addAttribute("desde", d);
        model.addAttribute("hasta", h);
        model.addAttribute("criticas", criticas);
        return "bitacora/lista";
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> exportar(@RequestParam(required = false) Integer usuario,
                                           @RequestParam(required = false) String accion,
                                           @RequestParam(required = false) String texto,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                           @RequestParam(defaultValue = "false") boolean criticas) {
        if (hasta.isBefore(desde)) throw new ReglaNegocioException("La fecha final no puede ser anterior a la inicial.");
        List<RegistroBitacora> lista = bitacora.paraExportar(usuario, accion, texto, desde, hasta, criticas);
        Reporte r = new Reporte("bitacora", "Bitácora de auditoría", "RF-21",
                (criticas ? "Solo acciones críticas. " : "") + "Inicios de sesión y acciones registradas, de la más reciente a la más antigua"
                        + (lista.size() == BitacoraService.MAX_EXPORTAR ? " (primeros " + BitacoraService.MAX_EXPORTAR + " registros)." : "."),
                desde, hasta);
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Tabla t = new Tabla("Registros", "Fecha y hora", "Usuario", "Acción", "Tabla", "#Registro", "Detalle");
        for (RegistroBitacora b : lista) {
            t.fila(b.getFechaHora().format(f), b.getUsuario(), b.getAccionTexto(), b.getTablaTexto(),
                    b.getIdRegistro() == null ? "" : String.valueOf(b.getIdRegistro()), b.getDetalle() == null ? "" : b.getDetalle());
        }
        r.indicador("Registros", String.valueOf(lista.size()));
        r.tabla(t);
        byte[] archivo = excel.generar(r, sesion.usuarioActual().getNombreCompleto());
        bitacora.registrar(sesion.idUsuarioActual(), "EXPORTAR_EXCEL", "bitacora", null, "Bitácora " + desde + " a " + hasta);
        return Descargas.excel(archivo, "bitacora-" + desde + "-a-" + hasta + ".xlsx");
    }
}
