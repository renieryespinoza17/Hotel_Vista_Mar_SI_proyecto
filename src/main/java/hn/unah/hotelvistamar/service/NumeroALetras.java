package hn.unah.hotelvistamar.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Escribe un monto en letras para la factura, como se acostumbra en Honduras:
 * 5549.00 → "CINCO MIL QUINIENTOS CUARENTA Y NUEVE LEMPIRAS CON 00/100".
 */
public final class NumeroALetras {

    private static final String[] UNIDADES = {"", "UN", "DOS", "TRES", "CUATRO", "CINCO", "SEIS", "SIETE", "OCHO", "NUEVE",
            "DIEZ", "ONCE", "DOCE", "TRECE", "CATORCE", "QUINCE", "DIECISÉIS", "DIECISIETE", "DIECIOCHO", "DIECINUEVE",
            "VEINTE", "VEINTIÚN", "VEINTIDÓS", "VEINTITRÉS", "VEINTICUATRO", "VEINTICINCO", "VEINTISÉIS", "VEINTISIETE",
            "VEINTIOCHO", "VEINTINUEVE"};
    private static final String[] DECENAS = {"", "", "", "TREINTA", "CUARENTA", "CINCUENTA", "SESENTA", "SETENTA", "OCHENTA", "NOVENTA"};
    private static final String[] CENTENAS = {"", "CIENTO", "DOSCIENTOS", "TRESCIENTOS", "CUATROCIENTOS", "QUINIENTOS",
            "SEISCIENTOS", "SETECIENTOS", "OCHOCIENTOS", "NOVECIENTOS"};

    private NumeroALetras() {
    }

    public static String lempiras(BigDecimal monto) {
        if (monto == null) monto = BigDecimal.ZERO;
        BigDecimal m = monto.abs().setScale(2, RoundingMode.HALF_UP);
        long entero = m.longValue();
        int centavos = m.remainder(BigDecimal.ONE).movePointRight(2).intValue();
        if (entero > 999_999_999L) throw new IllegalArgumentException("Monto demasiado grande para escribirlo en letras.");
        String letras = entero == 0 ? "CERO" : convertir(entero);
        String moneda = entero == 1 ? "LEMPIRA" : "LEMPIRAS";
        // "un millón de lempiras": cuando termina en millón exacto se usa "de"
        if (entero >= 1_000_000 && entero % 1_000_000 == 0) moneda = "DE " + moneda;
        return (monto.signum() < 0 ? "MENOS " : "") + letras + " " + moneda + " CON " + String.format("%02d", centavos) + "/100";
    }

    static String convertir(long n) {
        if (n == 0) return "";
        if (n >= 1_000_000) {
            long millones = n / 1_000_000;
            String inicio = millones == 1 ? "UN MILLÓN" : convertir(millones) + " MILLONES";
            return (inicio + " " + convertir(n % 1_000_000)).trim();
        }
        if (n >= 1000) {
            long miles = n / 1000;
            String inicio = miles == 1 ? "MIL" : convertir(miles) + " MIL";
            return (inicio + " " + convertir(n % 1000)).trim();
        }
        if (n >= 100) {
            if (n == 100) return "CIEN";
            return (CENTENAS[(int) (n / 100)] + " " + convertir(n % 100)).trim();
        }
        if (n < 30) return UNIDADES[(int) n];
        int d = (int) (n / 10), u = (int) (n % 10);
        return u == 0 ? DECENAS[d] : DECENAS[d] + " Y " + UNIDADES[u];
    }
}
