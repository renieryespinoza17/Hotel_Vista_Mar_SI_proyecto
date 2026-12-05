package hn.unah.hotelvistamar.controller;

import hn.unah.hotelvistamar.service.ReglaNegocioException;
import org.springframework.validation.BindingResult;

/** Pasa un error de regla de negocio al formulario, debajo del campo que corresponde. */
final class Formularios {

    private Formularios() {
    }

    static void agregarError(BindingResult br, ReglaNegocioException e) {
        if (e.getCampo() != null) {
            br.rejectValue(e.getCampo(), "regla", e.getMessage());
        } else {
            br.reject("regla", e.getMessage());
        }
    }
}
