package hn.unah.hotelvistamar.config;

import hn.unah.hotelvistamar.service.ReglaNegocioException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Errores de negocio que ocurren fuera de un formulario (registro inexistente, regla de la base de datos):
 * se regresa a la página anterior con el mensaje en rojo, en lugar de mostrar un error técnico.
 */
@ControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ReglaNegocioException.class)
    public String reglaNegocio(ReglaNegocioException e, HttpServletRequest request) {
        return volver(request, e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public String integridad(DataIntegrityViolationException e, HttpServletRequest request) {
        String causa = e.getMostSpecificCause() != null ? e.getMostSpecificCause().getMessage() : "";
        return volver(request, "La base de datos rechazó la operación: " + causa);
    }

    private String volver(HttpServletRequest request, String mensaje) {
        FlashMap flash = RequestContextUtils.getOutputFlashMap(request);
        flash.put("error", mensaje);
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/");
    }
}
