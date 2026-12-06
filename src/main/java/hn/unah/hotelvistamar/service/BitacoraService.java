package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.RegistroBitacora;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Bitácora de auditoría (RF-21): inicios de sesión y acciones críticas con usuario, fecha y hora.
 * Solo se inserta y se consulta; la aplicación nunca modifica ni borra registros de la bitácora.
 */
@Service
public class BitacoraService {

    public static final int POR_PAGINA = 25;
    public static final int MAX_EXPORTAR = 2000;

    private static final RowMapper<RegistroBitacora> MAPEO = (rs, n) -> new RegistroBitacora(
            rs.getLong("id_bitacora"), rs.getTimestamp("fecha_hora").toLocalDateTime(), rs.getString("username"),
            rs.getString("nombre_completo"), rs.getString("accion"), rs.getString("tabla_afectada"),
            (Integer) rs.getObject("id_registro", Integer.class), rs.getString("detalle"));

    private final JdbcTemplate jdbc;

    public BitacoraService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void registrar(Integer idUsuario, String accion, String tabla, Integer idRegistro, String detalle) {
        jdbc.update("INSERT INTO bitacora (id_usuario, accion, tabla_afectada, id_registro, detalle) VALUES (?, ?, ?, ?, ?)",
                idUsuario, accion, tabla, idRegistro, recortar(detalle, 255));
    }

    // =================================================================== consulta

    public Page<RegistroBitacora> buscar(Integer idUsuario, String accion, String texto, LocalDate desde, LocalDate hasta,
                                         boolean soloCriticas, int pagina) {
        List<Object> args = new ArrayList<>();
        String where = filtros(idUsuario, accion, texto, desde, hasta, soloCriticas, args);
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM bitacora b JOIN usuario u ON u.id_usuario = b.id_usuario" + where,
                Long.class, args.toArray());
        int p = Math.max(pagina, 0);
        List<Object> argsPagina = new ArrayList<>(args);
        argsPagina.add(POR_PAGINA);
        argsPagina.add(p * POR_PAGINA);
        List<RegistroBitacora> filas = jdbc.query(SELECT + where + " ORDER BY b.id_bitacora DESC LIMIT ? OFFSET ?",
                MAPEO, argsPagina.toArray());
        return new PageImpl<>(filas, PageRequest.of(p, POR_PAGINA), total == null ? 0 : total);
    }

    /** Para exportar a Excel: los registros más recientes con los mismos filtros (hasta 2000). */
    public List<RegistroBitacora> paraExportar(Integer idUsuario, String accion, String texto, LocalDate desde, LocalDate hasta,
                                               boolean soloCriticas) {
        List<Object> args = new ArrayList<>();
        String where = filtros(idUsuario, accion, texto, desde, hasta, soloCriticas, args);
        args.add(MAX_EXPORTAR);
        return jdbc.query(SELECT + where + " ORDER BY b.id_bitacora DESC LIMIT ?", MAPEO, args.toArray());
    }

    public List<String> acciones() {
        return jdbc.queryForList("SELECT DISTINCT accion FROM bitacora ORDER BY accion", String.class);
    }

    private static final String SELECT = """
            SELECT b.id_bitacora, b.fecha_hora, u.username, u.nombre_completo, b.accion, b.tabla_afectada,
                   b.id_registro, b.detalle
              FROM bitacora b JOIN usuario u ON u.id_usuario = b.id_usuario""";

    /** Arma el WHERE con parámetros (consultas preparadas, RNF-03): nunca se concatena lo que escribe el usuario. */
    private static String filtros(Integer idUsuario, String accion, String texto, LocalDate desde, LocalDate hasta,
                                  boolean soloCriticas, List<Object> args) {
        StringBuilder w = new StringBuilder(" WHERE 1 = 1");
        if (idUsuario != null) {
            w.append(" AND b.id_usuario = ?");
            args.add(idUsuario);
        }
        if (accion != null && !accion.isBlank()) {
            w.append(" AND b.accion = ?");
            args.add(accion.trim());
        }
        if (texto != null && !texto.isBlank()) {
            w.append(" AND (b.detalle LIKE ? OR b.tabla_afectada LIKE ?)");
            String patron = "%" + texto.trim() + "%";
            args.add(patron);
            args.add(patron);
        }
        if (desde != null) {
            w.append(" AND b.fecha_hora >= ?");
            args.add(desde);
        }
        if (hasta != null) {
            w.append(" AND b.fecha_hora < ?");
            args.add(hasta.plusDays(1));
        }
        if (soloCriticas) {
            w.append(" AND (b.accion LIKE 'CANCELAR%' OR b.accion LIKE 'ANULAR%' OR b.accion LIKE 'ELIMINAR%'"
                    + " OR b.accion IN ('LOGIN_FALLIDO', 'CIERRE_CAJA'))");
        }
        return w.toString();
    }

    private static String recortar(String texto, int max) {
        if (texto == null) return null;
        return texto.length() <= max ? texto : texto.substring(0, max);
    }
}
