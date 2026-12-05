package hn.unah.hotelvistamar.service;

/** Limpieza de los textos que escribe el usuario antes de guardarlos. */
public final class Textos {

    private Textos() {
    }

    /** Quita espacios al inicio y al final y deja un solo espacio entre palabras. */
    public static String limpiar(String texto) {
        if (texto == null) return null;
        String t = texto.trim().replaceAll("\\s+", " ");
        return t.isEmpty() ? null : t;
    }

    public static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
