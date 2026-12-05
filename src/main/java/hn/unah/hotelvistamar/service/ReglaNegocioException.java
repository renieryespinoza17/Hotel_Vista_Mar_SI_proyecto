package hn.unah.hotelvistamar.service;

/**
 * Error de una regla de negocio (dato repetido, operación no permitida…).
 * Si indica un campo, el controlador lo muestra debajo de ese campo del formulario.
 */
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
