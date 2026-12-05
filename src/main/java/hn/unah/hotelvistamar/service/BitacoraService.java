package hn.unah.hotelvistamar.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Registra en la tabla bitacora los inicios de sesión y las acciones críticas (RF-21).
 * Usa consultas preparadas con parámetros (?) para prevenir la inyección SQL.
 */
@Service
public class BitacoraService {

    private final JdbcTemplate jdbc;

    public BitacoraService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void registrar(Integer idUsuario, String accion, String tabla, Integer idRegistro, String detalle) {
        jdbc.update("INSERT INTO bitacora (id_usuario, accion, tabla_afectada, id_registro, detalle) VALUES (?, ?, ?, ?, ?)",
                idUsuario, accion, tabla, idRegistro, recortar(detalle, 255));
    }

    private static String recortar(String texto, int max) {
        if (texto == null) return null;
        return texto.length() <= max ? texto : texto.substring(0, max);
    }
}
