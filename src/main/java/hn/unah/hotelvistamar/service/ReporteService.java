package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.Grafico;
import hn.unah.hotelvistamar.dto.Reporte;
import hn.unah.hotelvistamar.dto.Tabla;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Reportes del gerente (RF-17 a RF-20, RF-26, RF-29, RF-33).
 * Todas las consultas son preparadas (parámetros con ?, RNF-03) y varias usan las vistas vw_* de la base de datos.
 */
@Service
public class ReporteService {

    /** Reportes disponibles: código → título. El orden es el del menú. */
    public static final Map<String, String> CATALOGO = new LinkedHashMap<>();

    static {
        CATALOGO.put("ocupacion", "Ocupación por mes");
        CATALOGO.put("ingresos", "Ingresos por mes");
        CATALOGO.put("eventos", "Eventos de salones");
        CATALOGO.put("servicios", "Servicios más vendidos");
        CATALOGO.put("mantenimiento", "Mantenimiento de habitaciones");
        CATALOGO.put("caja", "Cierres de caja");
        CATALOGO.put("canales", "Reservaciones por canal");
    }

    public static final int MAX_DIAS = 366 * 3;

    private static final List<String> NO_VIGENTES = List.of("Cancelada", "No se presentó");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Locale ES = Locale.forLanguageTag("es-HN");

    private final JdbcTemplate jdbc;

    public ReporteService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // =================================================================== entrada

    public Reporte generar(String codigo, LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return switch (codigo) {
            case "ocupacion" -> ocupacion(desde, hasta);
            case "ingresos" -> ingresos(desde, hasta);
            case "eventos" -> eventos(desde, hasta);
            case "servicios" -> servicios(desde, hasta);
            case "mantenimiento" -> mantenimiento(desde, hasta);
            case "caja" -> caja(desde, hasta);
            case "canales" -> canales(desde, hasta);
            default -> throw new ReglaNegocioException("El reporte \"" + codigo + "\" no existe.");
        };
    }

    public void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) throw new ReglaNegocioException("Indique la fecha inicial y la final.");
        if (hasta.isBefore(desde)) throw new ReglaNegocioException("La fecha final no puede ser anterior a la inicial.");
        if (ChronoUnit.DAYS.between(desde, hasta) > MAX_DIAS)
            throw new ReglaNegocioException("El período máximo de un reporte es de 3 años.");
    }

    /** Período por defecto: los últimos seis meses completos hasta el fin del mes actual. */
    public static LocalDate desdePorDefecto() { return YearMonth.now().minusMonths(5).atDay(1); }

    public static LocalDate hastaPorDefecto() { return YearMonth.now().atEndOfMonth(); }

    // =================================================================== RF-17 · ocupación

    public Reporte ocupacion(LocalDate desde, LocalDate hasta) {
        Reporte rep = new Reporte("ocupacion", "Ocupación por mes", "RF-17",
                "Noches ocupadas frente a noches disponibles (habitaciones activas × días). Una estadía que cruza dos meses se reparte entre ambos.",
                desde, hasta);

        // habitaciones activas por tipo
        Map<String, Integer> habitacionesPorTipo = new LinkedHashMap<>();
        jdbc.query("""
                SELECT t.nombre, COUNT(h.id_habitacion) AS n
                  FROM tipo_habitacion t LEFT JOIN habitacion h ON h.id_tipo = t.id_tipo AND h.activo = TRUE
                 GROUP BY t.id_tipo, t.nombre ORDER BY t.precio_base""",
                (RowCallbackHandler) rs -> habitacionesPorTipo.put(rs.getString("nombre"), rs.getInt("n")));
        int habitaciones = habitacionesPorTipo.values().stream().mapToInt(Integer::intValue).sum();

        Map<YearMonth, Integer> nochesMes = new TreeMap<>();
        Map<YearMonth, Set<Integer>> llegadasMes = new TreeMap<>();
        Map<String, Integer> nochesTipo = new LinkedHashMap<>();
        Set<Integer> reservaciones = new HashSet<>();
        for (YearMonth m = YearMonth.from(desde); !m.isAfter(YearMonth.from(hasta)); m = m.plusMonths(1)) {
            nochesMes.put(m, 0);
            llegadasMes.put(m, new HashSet<>());
        }
        habitacionesPorTipo.keySet().forEach(t -> nochesTipo.put(t, 0));

        jdbc.query("""
                SELECT r.id_reservacion, r.fecha_entrada, r.fecha_salida, t.nombre AS tipo
                  FROM reservacion r
                  JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
                  JOIN reservacion_habitacion rh ON rh.id_reservacion = r.id_reservacion
                  JOIN habitacion h ON h.id_habitacion = rh.id_habitacion
                  JOIN tipo_habitacion t ON t.id_tipo = h.id_tipo
                 WHERE e.nombre NOT IN (?, ?) AND r.fecha_entrada <= ? AND r.fecha_salida > ?""",
                (RowCallbackHandler) rs -> {
                    int id = rs.getInt("id_reservacion");
                    LocalDate entrada = rs.getObject("fecha_entrada", LocalDate.class);
                    LocalDate salida = rs.getObject("fecha_salida", LocalDate.class);
                    String tipo = rs.getString("tipo");
                    if (!entrada.isBefore(desde) && !entrada.isAfter(hasta)) {
                        llegadasMes.get(YearMonth.from(entrada)).add(id);
                        reservaciones.add(id);
                    }
                    LocalDate inicio = entrada.isBefore(desde) ? desde : entrada;
                    LocalDate fin = salida.minusDays(1).isAfter(hasta) ? hasta : salida.minusDays(1);
                    for (LocalDate d = inicio; !d.isAfter(fin); d = d.plusDays(1)) {
                        nochesMes.merge(YearMonth.from(d), 1, Integer::sum);
                        nochesTipo.merge(tipo, 1, Integer::sum);
                    }
                }, NO_VIGENTES.get(0), NO_VIGENTES.get(1), hasta, desde);

        Tabla porMes = new Tabla("Ocupación por mes", "Mes", "#Llegadas", "#Noches ocupadas", "#Noches disponibles", "#Ocupación");
        Grafico g = new Grafico("Porcentaje de ocupación por mes");
        int totalNoches = 0, totalDisponibles = 0, totalLlegadas = 0;
        for (Map.Entry<YearMonth, Integer> e : nochesMes.entrySet()) {
            YearMonth m = e.getKey();
            LocalDate ini = m.atDay(1).isBefore(desde) ? desde : m.atDay(1);
            LocalDate fin = m.atEndOfMonth().isAfter(hasta) ? hasta : m.atEndOfMonth();
            int dias = (int) ChronoUnit.DAYS.between(ini, fin) + 1;
            int disponibles = habitaciones * dias;
            double pct = porcentaje(e.getValue(), disponibles);
            int llegadas = llegadasMes.get(m).size();
            porMes.fila(mes(m), entero(llegadas), entero(e.getValue()), entero(disponibles), pct(pct));
            g.barra(mes(m), pct, pct(pct));
            totalNoches += e.getValue();
            totalDisponibles += disponibles;
            totalLlegadas += llegadas;
        }
        double pctTotal = porcentaje(totalNoches, totalDisponibles);
        porMes.total("Total del período", entero(totalLlegadas), entero(totalNoches), entero(totalDisponibles), pct(pctTotal));

        long diasRango = ChronoUnit.DAYS.between(desde, hasta) + 1;
        Tabla porTipo = new Tabla("Ocupación por tipo de habitación", "Tipo", "#Habitaciones", "#Noches ocupadas", "#Noches disponibles", "#Ocupación");
        habitacionesPorTipo.forEach((tipo, n) -> {
            int disponibles = (int) (n * diasRango);
            porTipo.fila(tipo, entero(n), entero(nochesTipo.get(tipo)), entero(disponibles), pct(porcentaje(nochesTipo.get(tipo), disponibles)));
        });
        porTipo.nota("Se toman las habitaciones activas de hoy. No cuentan las reservaciones canceladas ni las que no se presentaron.");

        rep.indicador("Ocupación promedio", pct(pctTotal))
                .indicador("Noches vendidas", entero(totalNoches))
                .indicador("Reservaciones con llegada en el período", entero(reservaciones.size()))
                .indicador("Habitaciones activas", entero(habitaciones));
        rep.setGrafico(g);
        return rep.tabla(porMes).tabla(porTipo);
    }

    // =================================================================== RF-18 · ingresos

    public Reporte ingresos(LocalDate desde, LocalDate hasta) {
        Reporte rep = new Reporte("ingresos", "Ingresos por mes", "RF-18",
                "Ingresos facturados (facturas emitidas, sin las anuladas), separados por tipo de habitación, servicios adicionales y eventos.",
                desde, hasta);
        List<String> tipos = jdbc.queryForList("SELECT nombre FROM tipo_habitacion ORDER BY precio_base", String.class);
        Map<YearMonth, Map<String, BigDecimal>> datos = new TreeMap<>();
        for (YearMonth m = YearMonth.from(desde); !m.isAfter(YearMonth.from(hasta)); m = m.plusMonths(1)) datos.put(m, new HashMap<>());
        LocalDate fin = hasta.plusDays(1);

        // alojamiento y recargos por tipo de habitación (facturas finales de hospedaje)
        jdbc.query("""
                SELECT DATE_FORMAT(f.fecha_emision, '%Y-%m') AS mes, t.nombre AS tipo,
                       SUM(rh.subtotal_alojamiento) AS alojamiento, SUM(rh.recargo_checkin) AS recargos
                  FROM factura f
                  JOIN reservacion_habitacion rh ON rh.id_reservacion = f.id_reservacion
                  JOIN habitacion h ON h.id_habitacion = rh.id_habitacion
                  JOIN tipo_habitacion t ON t.id_tipo = h.id_tipo
                 WHERE f.estado = 'Emitida' AND f.tipo = 'Final' AND f.fecha_emision >= ? AND f.fecha_emision < ?
                 GROUP BY DATE_FORMAT(f.fecha_emision, '%Y-%m'), t.nombre""",
                (RowCallbackHandler) rs -> {
                    Map<String, BigDecimal> m = datos.get(YearMonth.parse(rs.getString("mes")));
                    if (m == null) return;
                    m.merge(rs.getString("tipo"), rs.getBigDecimal("alojamiento"), BigDecimal::add);
                    m.merge("Recargos", rs.getBigDecimal("recargos"), BigDecimal::add);
                }, desde, fin);

        // servicios y eventos desde la vista vw_ingresos_mensuales
        jdbc.query("""
                SELECT mes, tipo_linea, ingreso_sin_impuestos FROM vw_ingresos_mensuales
                 WHERE mes BETWEEN ? AND ? AND tipo_linea IN ('Servicio', 'Salon')""",
                (RowCallbackHandler) rs -> {
                    Map<String, BigDecimal> m = datos.get(YearMonth.parse(rs.getString("mes")));
                    if (m == null) return;
                    m.merge("Servicio".equals(rs.getString("tipo_linea")) ? "Servicios" : "Eventos",
                            rs.getBigDecimal("ingreso_sin_impuestos"), BigDecimal::add);
                }, YearMonth.from(desde).toString(), YearMonth.from(hasta).toString());

        // impuestos y total por mes
        jdbc.query("""
                SELECT DATE_FORMAT(fecha_emision, '%Y-%m') AS mes, SUM(subtotal) AS subtotal, SUM(isv) AS isv,
                       SUM(impuesto_turismo) AS turismo, SUM(total) AS total
                  FROM factura WHERE estado = 'Emitida' AND fecha_emision >= ? AND fecha_emision < ?
                 GROUP BY DATE_FORMAT(fecha_emision, '%Y-%m')""",
                (RowCallbackHandler) rs -> {
                    Map<String, BigDecimal> m = datos.get(YearMonth.parse(rs.getString("mes")));
                    if (m == null) return;
                    m.put("_subtotal", rs.getBigDecimal("subtotal"));
                    m.put("_isv", rs.getBigDecimal("isv"));
                    m.put("_turismo", rs.getBigDecimal("turismo"));
                    m.put("_total", rs.getBigDecimal("total"));
                }, desde, fin);

        List<String> columnas = new ArrayList<>();
        columnas.add("Mes");
        tipos.forEach(t -> columnas.add("#" + t));
        columnas.addAll(List.of("#Recargos", "#Servicios", "#Eventos", "#Subtotal", "#ISV 15 %", "#Turismo 4 %", "#Total facturado"));
        List<String> claves = new ArrayList<>(tipos);
        claves.addAll(List.of("Recargos", "Servicios", "Eventos", "_subtotal", "_isv", "_turismo", "_total"));

        Tabla t = new Tabla("Ingresos facturados por mes (lempiras)", columnas.toArray(String[]::new));
        Map<String, BigDecimal> totales = new HashMap<>();
        Grafico g = new Grafico("Total facturado por mes");
        datos.forEach((mes, valores) -> {
            List<String> fila = new ArrayList<>();
            fila.add(mes(mes));
            for (String k : claves) {
                BigDecimal v = valores.getOrDefault(k, BigDecimal.ZERO);
                fila.add(numero(v));
                totales.merge(k, v, BigDecimal::add);
            }
            t.fila(fila.toArray(String[]::new));
            BigDecimal total = valores.getOrDefault("_total", BigDecimal.ZERO);
            g.barra(mes(mes), total.doubleValue(), lempiras(total));
        });
        List<String> filaTotal = new ArrayList<>();
        filaTotal.add("Total");
        for (String k : claves) filaTotal.add(numero(totales.getOrDefault(k, BigDecimal.ZERO)));
        t.total(filaTotal.toArray(String[]::new));
        t.nota("Las columnas por tipo de habitación son el alojamiento facturado en el check-out. Eventos incluye anticipos y saldos. "
                + "El subtotal es sin impuestos; el total incluye ISV e impuesto de turismo.");

        BigDecimal alojamiento = tipos.stream().map(x -> totales.getOrDefault(x, BigDecimal.ZERO)).reduce(BigDecimal.ZERO, BigDecimal::add);
        Integer anuladas = jdbc.queryForObject("SELECT COUNT(*) FROM factura WHERE estado = 'Anulada' AND fecha_emision >= ? AND fecha_emision < ?",
                Integer.class, desde, fin);
        rep.indicador("Total facturado", lempiras(totales.getOrDefault("_total", BigDecimal.ZERO)))
                .indicador("Alojamiento", lempiras(alojamiento))
                .indicador("Servicios adicionales", lempiras(totales.getOrDefault("Servicios", BigDecimal.ZERO)))
                .indicador("Eventos", lempiras(totales.getOrDefault("Eventos", BigDecimal.ZERO)))
                .indicador("Facturas anuladas", entero(anuladas == null ? 0 : anuladas));
        rep.setGrafico(g);
        return rep.tabla(t);
    }

    // =================================================================== RF-19 · eventos

    public Reporte eventos(LocalDate desde, LocalDate hasta) {
        Reporte rep = new Reporte("eventos", "Eventos de salones", "RF-19",
                "Eventos con fecha en el período: monto contratado, lo facturado, y en los cancelados el reembolso y la comisión retenida.",
                desde, hasta);
        Tabla detalle = new Tabla("Detalle de eventos", "Código", "Fecha", "Salón", "Tipo", "Estado",
                "#Contratado", "#Facturado", "#Reembolsado", "#Retenido");
        Map<String, BigDecimal[]> porSalon = new LinkedHashMap<>();
        Map<String, int[]> conteoSalon = new LinkedHashMap<>();
        BigDecimal[] tot = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
        int[] cuenta = {0, 0};
        jdbc.query("""
                SELECT v.codigo, v.salon, v.tipo_evento, v.fecha_evento, v.estado, v.monto_contratado,
                       v.reembolsado, v.retenido, COALESCE(x.facturado, 0) AS facturado
                  FROM vw_eventos_resumen v
                  LEFT JOIN (SELECT rs.codigo, SUM(f.subtotal) AS facturado
                               FROM factura f JOIN reservacion_salon rs ON rs.id_res_salon = f.id_res_salon
                              WHERE f.estado = 'Emitida' GROUP BY rs.codigo) x ON x.codigo = v.codigo
                 WHERE v.fecha_evento BETWEEN ? AND ?
                 ORDER BY v.fecha_evento, v.codigo""",
                (RowCallbackHandler) rs -> {
                    String estado = rs.getString("estado");
                    boolean cancelado = NO_VIGENTES.contains(estado);
                    BigDecimal contratado = rs.getBigDecimal("monto_contratado");
                    BigDecimal facturado = rs.getBigDecimal("facturado");
                    BigDecimal reembolsado = rs.getBigDecimal("reembolsado");
                    BigDecimal retenido = rs.getBigDecimal("retenido");
                    detalle.fila(rs.getString("codigo"), rs.getObject("fecha_evento", LocalDate.class).format(FECHA),
                            rs.getString("salon"), rs.getString("tipo_evento"), estado,
                            numero(contratado), numero(facturado), numero(reembolsado), numero(retenido));
                    tot[0] = tot[0].add(cancelado ? BigDecimal.ZERO : contratado);
                    tot[1] = tot[1].add(facturado);
                    tot[2] = tot[2].add(reembolsado);
                    tot[3] = tot[3].add(retenido);
                    cuenta[0]++;
                    if (cancelado) cuenta[1]++;
                    String salon = rs.getString("salon");
                    BigDecimal[] s = porSalon.computeIfAbsent(salon, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
                    if (!cancelado) s[0] = s[0].add(contratado);
                    s[1] = s[1].add(retenido);
                    int[] c = conteoSalon.computeIfAbsent(salon, k -> new int[]{0, 0});
                    c[0]++;
                    if (cancelado) c[1]++;
                }, desde, hasta);
        detalle.total("Total", "", "", "", "", numero(tot[0]), numero(tot[1]), numero(tot[2]), numero(tot[3]));
        detalle.nota("Contratado = salón + servicios, sin ISV (en el total no se suman los cancelados). "
                + "Facturado = facturas emitidas sin ISV. Reembolsado y retenido salen de lo pagado (con ISV).");

        Tabla resumen = new Tabla("Resumen por salón", "Salón", "#Eventos", "#Cancelados", "#Contratado vigente", "#Retenido por cancelaciones");
        Grafico g = new Grafico("Monto contratado por salón");
        porSalon.forEach((salon, v) -> {
            resumen.fila(salon, entero(conteoSalon.get(salon)[0]), entero(conteoSalon.get(salon)[1]), numero(v[0]), numero(v[1]));
            g.barra(salon, v[0].doubleValue(), lempiras(v[0]));
        });

        rep.indicador("Eventos en el período", entero(cuenta[0]))
                .indicador("Cancelados", entero(cuenta[1]))
                .indicador("Contratado vigente", lempiras(tot[0]))
                .indicador("Retenido por cancelaciones", lempiras(tot[3]));
        rep.setGrafico(g);
        return rep.tabla(detalle).tabla(resumen);
    }

    // =================================================================== RF-20 · servicios más vendidos

    public Reporte servicios(LocalDate desde, LocalDate hasta) {
        Reporte rep = new Reporte("servicios", "Servicios más vendidos", "RF-20",
                "Servicios adicionales cargados a huéspedes y contratados en eventos vigentes, ordenados por ingreso.",
                desde, hasta);
        List<Object[]> filas = new ArrayList<>();
        jdbc.query("""
                SELECT s.nombre, c.nombre AS categoria, c.aplica_a, SUM(x.cantidad) AS unidades, SUM(x.subtotal) AS ingreso
                  FROM (SELECT id_servicio, cantidad, subtotal FROM consumo_servicio
                         WHERE fecha_consumo >= ? AND fecha_consumo < ?
                        UNION ALL
                        SELECT rss.id_servicio, rss.cantidad, rss.subtotal
                          FROM reservacion_salon_servicio rss
                          JOIN reservacion_salon rs ON rs.id_res_salon = rss.id_res_salon
                          JOIN estado_reservacion e ON e.id_estado_res = rs.id_estado_res
                         WHERE e.nombre NOT IN (?, ?) AND rs.fecha_evento BETWEEN ? AND ?) x
                  JOIN servicio s ON s.id_servicio = x.id_servicio
                  JOIN categoria_servicio c ON c.id_categoria = s.id_categoria
                 GROUP BY s.id_servicio, s.nombre, c.nombre, c.aplica_a
                 ORDER BY ingreso DESC, unidades DESC""",
                (RowCallbackHandler) rs -> filas.add(new Object[]{rs.getString("nombre"), rs.getString("categoria"),
                        rs.getString("aplica_a"), rs.getBigDecimal("unidades"), rs.getBigDecimal("ingreso")}),
                desde, hasta.plusDays(1), NO_VIGENTES.get(0), NO_VIGENTES.get(1), desde, hasta);

        BigDecimal total = filas.stream().map(f -> (BigDecimal) f[4]).reduce(BigDecimal.ZERO, BigDecimal::add);
        Tabla t = new Tabla("Ranking de servicios", "#N.º", "Servicio", "Categoría", "Uso", "#Unidades", "#Ingreso (sin ISV)", "#% del total");
        Grafico g = new Grafico("Ingreso por servicio");
        int i = 1;
        for (Object[] f : filas) {
            BigDecimal ingreso = (BigDecimal) f[4];
            double pct = total.signum() == 0 ? 0 : ingreso.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP).doubleValue();
            t.fila(entero(i++), (String) f[0], (String) f[1], "Habitacion".equals(f[2]) ? "Huéspedes" : "Eventos",
                    numero((BigDecimal) f[3]), numero(ingreso), pct(pct));
            if (i <= 11) g.barra((String) f[0], ingreso.doubleValue(), lempiras(ingreso));
        }
        t.total("", "Total", "", "", "", numero(total), filas.isEmpty() ? "" : "100.0 %");

        rep.indicador("Servicios vendidos", entero(filas.size()))
                .indicador("Ingreso por servicios", lempiras(total))
                .indicador("Más vendido", filas.isEmpty() ? "—" : (String) filas.get(0)[0]);
        rep.setGrafico(g);
        return rep.tabla(t);
    }

    // =================================================================== RF-26 · mantenimiento

    public Reporte mantenimiento(LocalDate desde, LocalDate hasta) {
        Reporte rep = new Reporte("mantenimiento", "Mantenimiento de habitaciones", "RF-26",
                "Tareas reportadas en el período: estado, tiempo promedio de atención (de que se reporta a que se termina), costo de repuestos y habitaciones fuera de servicio.",
                desde, hasta);
        LocalDate fin = hasta.plusDays(1);

        Tabla porEstado = new Tabla("Tareas por estado", "Estado", "#Tareas");
        int[] total = {0};
        jdbc.query("""
                SELECT estado, COUNT(*) AS n FROM vw_mantenimiento
                 WHERE fecha_reporte >= ? AND fecha_reporte < ? GROUP BY estado ORDER BY n DESC""",
                (RowCallbackHandler) rs -> {
                    porEstado.fila(rs.getString("estado"), entero(rs.getInt("n")));
                    total[0] += rs.getInt("n");
                }, desde, fin);
        porEstado.total("Total", entero(total[0]));

        Tabla porTipo = new Tabla("Por tipo de tarea", "Tipo", "#Tareas", "#Terminadas", "#Tiempo promedio de atención", "#Costo de repuestos");
        BigDecimal[] costoTotal = {BigDecimal.ZERO};
        long[] minutosTotal = {0, 0};
        jdbc.query("""
                SELECT tipo, COUNT(*) AS n, SUM(estado = 'Terminada') AS terminadas,
                       AVG(CASE WHEN estado = 'Terminada' THEN minutos_atencion END) AS promedio,
                       SUM(CASE WHEN estado = 'Terminada' THEN minutos_atencion ELSE 0 END) AS minutos,
                       SUM(costo) AS costo
                  FROM vw_mantenimiento WHERE fecha_reporte >= ? AND fecha_reporte < ?
                 GROUP BY tipo ORDER BY n DESC""",
                (RowCallbackHandler) rs -> {
                    double prom = rs.getDouble("promedio");
                    boolean sinTerminadas = rs.wasNull();
                    porTipo.fila(rs.getString("tipo"), entero(rs.getInt("n")), entero(rs.getInt("terminadas")),
                            sinTerminadas ? "—" : duracion(Math.round(prom)), numero(rs.getBigDecimal("costo")));
                    costoTotal[0] = costoTotal[0].add(rs.getBigDecimal("costo"));
                    minutosTotal[0] += rs.getLong("minutos");
                    minutosTotal[1] += rs.getInt("terminadas");
                }, desde, fin);
        String promedioGeneral = minutosTotal[1] == 0 ? "—" : duracion(Math.round((double) minutosTotal[0] / minutosTotal[1]));
        porTipo.total("Total", entero(total[0]), entero((int) minutosTotal[1]), promedioGeneral, numero(costoTotal[0]));

        Tabla porHabitacion = new Tabla("Costo por habitación", "Habitación", "#Tareas", "#Correctivas o preventivas", "#Costo de repuestos");
        Grafico g = new Grafico("Costo de repuestos por habitación");
        jdbc.query("""
                SELECT habitacion, COUNT(*) AS n, SUM(tipo LIKE 'Mantenimiento%') AS mant, SUM(costo) AS costo
                  FROM vw_mantenimiento WHERE fecha_reporte >= ? AND fecha_reporte < ?
                 GROUP BY habitacion ORDER BY costo DESC, n DESC, habitacion""",
                (RowCallbackHandler) rs -> {
                    porHabitacion.fila(rs.getString("habitacion"), entero(rs.getInt("n")), entero(rs.getInt("mant")), numero(rs.getBigDecimal("costo")));
                    if (rs.getBigDecimal("costo").signum() > 0)
                        g.barra("Hab. " + rs.getString("habitacion"), rs.getBigDecimal("costo").doubleValue(), lempiras(rs.getBigDecimal("costo")));
                }, desde, fin);

        Tabla fuera = new Tabla("Habitaciones fuera de servicio hoy", "Habitación", "Tipo", "Motivo", "Reportada", "Responsable");
        jdbc.query("""
                SELECT h.numero, t.nombre AS tipo_hab, x.descripcion, x.fecha_reporte, u.nombre_completo AS responsable
                  FROM habitacion h
                  JOIN estado_habitacion e ON e.id_estado_hab = h.id_estado_hab
                  JOIN tipo_habitacion t ON t.id_tipo = h.id_tipo
                  LEFT JOIN tarea_habitacion x ON x.id_tarea = (
                        SELECT MAX(t2.id_tarea) FROM tarea_habitacion t2
                          JOIN estado_tarea et ON et.id_estado_tarea = t2.id_estado_tarea
                         WHERE t2.id_habitacion = h.id_habitacion AND et.nombre IN ('Pendiente', 'En proceso'))
                  LEFT JOIN usuario u ON u.id_usuario = x.id_usuario_asignado
                 WHERE e.nombre = 'Mantenimiento' AND h.activo = TRUE
                 ORDER BY h.numero""",
                (RowCallbackHandler) rs -> {
                    java.sql.Timestamp ts = rs.getTimestamp("fecha_reporte");
                    fuera.fila(rs.getString("numero"), rs.getString("tipo_hab"),
                            rs.getString("descripcion") == null ? "Sin tarea registrada" : rs.getString("descripcion"),
                            ts == null ? "—" : ts.toLocalDateTime().format(FECHA_HORA),
                            rs.getString("responsable") == null ? "Sin asignar" : rs.getString("responsable"));
                });

        rep.indicador("Tareas reportadas", entero(total[0]))
                .indicador("Tiempo promedio de atención", promedioGeneral)
                .indicador("Costo de repuestos", lempiras(costoTotal[0]))
                .indicador("Fuera de servicio hoy", entero(fuera.getFilas().size()));
        rep.setGrafico(g);
        return rep.tabla(porEstado).tabla(porTipo).tabla(porHabitacion).tabla(fuera);
    }

    // =================================================================== RF-29 · cierres de caja

    public Reporte caja(LocalDate desde, LocalDate hasta) {
        Reporte rep = new Reporte("caja", "Cierres de caja", "RF-29",
                "Turnos abiertos en el período con lo cobrado por método de pago (cobros menos reembolsos), el arqueo y las diferencias.",
                desde, hasta);
        LocalDate fin = hasta.plusDays(1);
        List<String> metodos = jdbc.queryForList("SELECT nombre FROM metodo_pago ORDER BY id_metodo", String.class);

        Map<Integer, Map<String, BigDecimal>> netoTurno = new HashMap<>();
        Map<String, BigDecimal[]> porMetodo = new LinkedHashMap<>();
        metodos.forEach(m -> porMetodo.put(m, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO}));
        jdbc.query("""
                SELECT p.id_turno, m.nombre AS metodo,
                       SUM(CASE WHEN p.tipo = 'Cobro' THEN p.monto ELSE 0 END) AS cobros,
                       SUM(CASE WHEN p.tipo = 'Reembolso' THEN p.monto ELSE 0 END) AS reembolsos
                  FROM pago p
                  JOIN metodo_pago m ON m.id_metodo = p.id_metodo
                  JOIN turno_caja t ON t.id_turno = p.id_turno
                 WHERE t.fecha_apertura >= ? AND t.fecha_apertura < ?
                 GROUP BY p.id_turno, m.nombre""",
                (RowCallbackHandler) rs -> {
                    BigDecimal cobros = rs.getBigDecimal("cobros");
                    BigDecimal reembolsos = rs.getBigDecimal("reembolsos");
                    netoTurno.computeIfAbsent(rs.getInt("id_turno"), k -> new HashMap<>())
                            .put(rs.getString("metodo"), cobros.subtract(reembolsos));
                    BigDecimal[] pm = porMetodo.computeIfAbsent(rs.getString("metodo"), k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
                    pm[0] = pm[0].add(cobros);
                    pm[1] = pm[1].add(reembolsos);
                }, desde, fin);

        List<String> cols = new ArrayList<>(List.of("#Turno", "Recepcionista", "Apertura", "Cierre", "Estado"));
        metodos.forEach(m -> cols.add("#" + m));
        cols.addAll(List.of("#Esperado", "#Contado", "#Diferencia"));
        Tabla turnos = new Tabla("Turnos de caja", cols.toArray(String[]::new));

        Map<String, Object[]> porUsuario = new LinkedHashMap<>(); // turnos, neto, diferencias, turnos con diferencia
        BigDecimal[] sumaDif = {BigDecimal.ZERO};
        int[] conDif = {0};
        jdbc.query("""
                SELECT id_turno, recepcionista, fecha_apertura, fecha_cierre, monto_inicial, efectivo_esperado,
                       efectivo_contado, diferencia, estado
                  FROM vw_cierres_caja WHERE fecha_apertura >= ? AND fecha_apertura < ?
                 ORDER BY fecha_apertura""",
                (RowCallbackHandler) rs -> {
                    int id = rs.getInt("id_turno");
                    Map<String, BigDecimal> neto = netoTurno.getOrDefault(id, Map.of());
                    List<String> fila = new ArrayList<>();
                    fila.add(String.valueOf(id));
                    fila.add(rs.getString("recepcionista"));
                    fila.add(rs.getTimestamp("fecha_apertura").toLocalDateTime().format(FECHA_HORA));
                    java.sql.Timestamp cierre = rs.getTimestamp("fecha_cierre");
                    fila.add(cierre == null ? "—" : cierre.toLocalDateTime().format(FECHA_HORA));
                    fila.add(rs.getString("estado"));
                    BigDecimal totalTurno = BigDecimal.ZERO;
                    for (String m : metodos) {
                        BigDecimal v = neto.getOrDefault(m, BigDecimal.ZERO);
                        fila.add(numero(v));
                        totalTurno = totalTurno.add(v);
                    }
                    BigDecimal dif = rs.getBigDecimal("diferencia");
                    fila.add(rs.getBigDecimal("efectivo_esperado") == null ? "—" : numero(rs.getBigDecimal("efectivo_esperado")));
                    fila.add(rs.getBigDecimal("efectivo_contado") == null ? "—" : numero(rs.getBigDecimal("efectivo_contado")));
                    fila.add(dif == null ? "—" : numero(dif));
                    turnos.fila(fila.toArray(String[]::new));

                    Object[] u = porUsuario.computeIfAbsent(rs.getString("recepcionista"), k -> new Object[]{0, BigDecimal.ZERO, BigDecimal.ZERO, 0});
                    u[0] = (Integer) u[0] + 1;
                    u[1] = ((BigDecimal) u[1]).add(totalTurno);
                    if (dif != null) {
                        u[2] = ((BigDecimal) u[2]).add(dif);
                        sumaDif[0] = sumaDif[0].add(dif);
                        if (dif.signum() != 0) {
                            u[3] = (Integer) u[3] + 1;
                            conDif[0]++;
                        }
                    }
                }, desde, fin);
        turnos.nota("Los montos por método son cobros menos reembolsos del turno. Diferencia = contado - esperado (negativa = faltante).");

        Tabla usuarios = new Tabla("Por recepcionista", "Recepcionista", "#Turnos", "#Cobrado neto", "#Diferencias acumuladas", "#Turnos con diferencia");
        porUsuario.forEach((nombre, u) -> usuarios.fila(nombre, entero((Integer) u[0]), numero((BigDecimal) u[1]),
                numero((BigDecimal) u[2]), entero((Integer) u[3])));

        Tabla mets = new Tabla("Ingresos por método de pago", "Método", "#Cobros", "#Reembolsos", "#Neto");
        Grafico g = new Grafico("Neto cobrado por método de pago");
        BigDecimal[] t = {BigDecimal.ZERO, BigDecimal.ZERO};
        porMetodo.forEach((m, v) -> {
            BigDecimal neto = v[0].subtract(v[1]);
            mets.fila(m, numero(v[0]), numero(v[1]), numero(neto));
            g.barra(m, Math.max(0, neto.doubleValue()), lempiras(neto));
            t[0] = t[0].add(v[0]);
            t[1] = t[1].add(v[1]);
        });
        mets.total("Total", numero(t[0]), numero(t[1]), numero(t[0].subtract(t[1])));

        rep.indicador("Turnos", entero(turnos.getFilas().size()))
                .indicador("Cobrado neto", lempiras(t[0].subtract(t[1])))
                .indicador("Suma de diferencias", lempiras(sumaDif[0]))
                .indicador("Turnos con diferencia", entero(conDif[0]));
        rep.setGrafico(g);
        return rep.tabla(turnos).tabla(usuarios).tabla(mets);
    }

    // =================================================================== RF-33 · canales

    public Reporte canales(LocalDate desde, LocalDate hasta) {
        Reporte rep = new Reporte("canales", "Reservaciones por canal", "RF-33",
                "Reservaciones registradas en el período según el canal por el que llegaron.", desde, hasta);
        List<Object[]> filas = new ArrayList<>();
        jdbc.query("""
                SELECT c.nombre,
                       COUNT(r.id_reservacion) AS reservaciones,
                       COALESCE(SUM(e.nombre IN (?, ?)), 0) AS perdidas,
                       COALESCE(SUM(CASE WHEN e.nombre NOT IN (?, ?) THEN DATEDIFF(r.fecha_salida, r.fecha_entrada) END), 0) AS noches,
                       COALESCE(SUM(CASE WHEN e.nombre NOT IN (?, ?) THEN
                                (SELECT SUM(rh.subtotal_alojamiento) FROM reservacion_habitacion rh
                                  WHERE rh.id_reservacion = r.id_reservacion) END), 0) AS monto
                  FROM canal_reserva c
                  LEFT JOIN reservacion r ON r.id_canal = c.id_canal
                        AND r.fecha_registro >= ? AND r.fecha_registro < ?
                  LEFT JOIN estado_reservacion e ON e.id_estado_res = r.id_estado_res
                 GROUP BY c.id_canal, c.nombre
                 ORDER BY reservaciones DESC, c.nombre""",
                (RowCallbackHandler) rs -> filas.add(new Object[]{rs.getString("nombre"), rs.getInt("reservaciones"),
                        rs.getInt("perdidas"), rs.getInt("noches"), rs.getBigDecimal("monto")}),
                NO_VIGENTES.get(0), NO_VIGENTES.get(1), NO_VIGENTES.get(0), NO_VIGENTES.get(1),
                NO_VIGENTES.get(0), NO_VIGENTES.get(1), desde, hasta.plusDays(1));

        int total = filas.stream().mapToInt(f -> (Integer) f[1]).sum();
        Tabla t = new Tabla("Reservaciones por canal", "Canal", "#Reservaciones", "#% del total", "#Canceladas o no llegaron",
                "#Noches vendidas", "#Alojamiento vendido");
        Grafico g = new Grafico("Reservaciones por canal");
        int perdidas = 0, noches = 0;
        BigDecimal monto = BigDecimal.ZERO;
        for (Object[] f : filas) {
            int n = (Integer) f[1];
            t.fila((String) f[0], entero(n), pct(porcentaje(n, total)), entero((Integer) f[2]), entero((Integer) f[3]), numero((BigDecimal) f[4]));
            g.barra((String) f[0], n, entero(n));
            perdidas += (Integer) f[2];
            noches += (Integer) f[3];
            monto = monto.add((BigDecimal) f[4]);
        }
        t.total("Total", entero(total), total == 0 ? "—" : "100.0 %", entero(perdidas), entero(noches), numero(monto));
        t.nota("Se cuenta por fecha de registro de la reservación. Noches y alojamiento solo de las reservaciones vigentes (sin canceladas ni no presentadas), sin impuestos.");

        rep.indicador("Reservaciones registradas", entero(total))
                .indicador("Canal principal", total == 0 ? "—" : (String) filas.get(0)[0])
                .indicador("Canceladas o no llegaron", entero(perdidas))
                .indicador("Alojamiento vendido", lempiras(monto));
        rep.setGrafico(g);
        return rep.tabla(t);
    }

    // =================================================================== formato

    private static DecimalFormat formato(String patron) {
        return new DecimalFormat(patron, DecimalFormatSymbols.getInstance(Locale.US));
    }

    static String numero(BigDecimal v) {
        return formato("#,##0.00").format(v == null ? BigDecimal.ZERO : v);
    }

    static String lempiras(BigDecimal v) {
        return "L " + numero(v);
    }

    static String entero(long n) {
        return formato("#,##0").format(n);
    }

    static String pct(double p) {
        return formato("0.0").format(p) + " %";
    }

    static double porcentaje(long parte, long total) {
        return total == 0 ? 0 : Math.round(1000.0 * parte / total) / 10.0;
    }

    static String duracion(long minutos) {
        if (minutos < 60) return minutos + " min";
        long h = minutos / 60, m = minutos % 60;
        if (h >= 48) return (h / 24) + " d " + (h % 24) + " h";
        return h + " h" + (m > 0 ? " " + m + " min" : "");
    }

    static String mes(YearMonth m) {
        String s = m.format(DateTimeFormatter.ofPattern("MMMM yyyy", ES));
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
