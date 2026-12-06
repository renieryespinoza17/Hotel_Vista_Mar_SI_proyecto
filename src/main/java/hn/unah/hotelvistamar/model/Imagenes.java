package hn.unah.hotelvistamar.model;

import java.text.Normalizer;

/**
 * Ubica la foto de un tipo de habitación o de un salón por su nombre, sin guardar rutas en la base de datos:
 * "Junior Suite" → /img/habitaciones/junior-suite.jpg. Para cambiar una foto basta reemplazar el archivo.
 * Si el archivo no existe, la página muestra la imagen de respaldo.
 */
public final class Imagenes {

    public static final String RESPALDO_HABITACION = "/img/habitaciones/generica.svg";
    public static final String RESPALDO_SALON = "/img/salones/generico.svg";

    private Imagenes() {
    }

    /** "Suite familiar" → "suite-familiar"; quita tildes, ñ → n y caracteres raros. */
    public static String slug(String nombre) {
        if (nombre == null || nombre.isBlank()) return "sin-nombre";
        String s = Normalizer.normalize(nombre.trim().toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        s = s.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return s.isEmpty() ? "sin-nombre" : s;
    }
}
