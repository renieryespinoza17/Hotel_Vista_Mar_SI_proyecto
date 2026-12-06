package hn.unah.hotelvistamar.dto;

import java.time.LocalDateTime;
import java.util.Map;

/** Una línea de la bitácora de auditoría (RF-21). */
public class RegistroBitacora {

    private final long id;
    private final LocalDateTime fechaHora;
    private final String usuario;
    private final String nombreUsuario;
    private final String accion;
    private final String tabla;
    private final Integer idRegistro;
    private final String detalle;

    public RegistroBitacora(long id, LocalDateTime fechaHora, String usuario, String nombreUsuario, String accion,
                            String tabla, Integer idRegistro, String detalle) {
        this.id = id;
        this.fechaHora = fechaHora;
        this.usuario = usuario;
        this.nombreUsuario = nombreUsuario;
        this.accion = accion;
        this.tabla = tabla;
        this.idRegistro = idRegistro;
        this.detalle = detalle;
    }

    private static final Map<String, String> TABLAS = Map.ofEntries(
            Map.entry("reservacion", "Reservación"), Map.entry("reservacion_salon", "Evento"),
            Map.entry("reservacion_habitacion", "Habitación reservada"), Map.entry("consumo_servicio", "Consumo"),
            Map.entry("factura", "Factura"), Map.entry("pago", "Pago"), Map.entry("turno_caja", "Turno de caja"),
            Map.entry("cai", "CAI"), Map.entry("cliente", "Cliente"), Map.entry("usuario", "Usuario"),
            Map.entry("habitacion", "Habitación"), Map.entry("tipo_habitacion", "Tipo de habitación"),
            Map.entry("servicio", "Servicio"), Map.entry("salon", "Salón"), Map.entry("temporada", "Temporada"),
            Map.entry("politica_cancelacion", "Política de cancelación"), Map.entry("tarea_habitacion", "Tarea"),
            Map.entry("cancelacion", "Cancelación"), Map.entry("bitacora", "Bitácora"));

    private static final Map<String, String> ACCIONES = Map.ofEntries(
            Map.entry("LOGIN", "Inicio de sesión"), Map.entry("LOGIN_FALLIDO", "Intento de sesión fallido"),
            Map.entry("LOGOUT", "Cierre de sesión"), Map.entry("CREAR", "Crear"), Map.entry("MODIFICAR", "Modificar"),
            Map.entry("ELIMINAR", "Eliminar"), Map.entry("CANCELAR", "Cancelar"), Map.entry("ANULAR", "Anular"),
            Map.entry("CONFIRMAR", "Confirmar"), Map.entry("FINALIZAR", "Finalizar"), Map.entry("ACTIVAR", "Activar"),
            Map.entry("DESACTIVAR", "Desactivar"), Map.entry("CHECKIN", "Check-in"), Map.entry("CHECKOUT", "Check-out"),
            Map.entry("NO_SE_PRESENTO", "No se presentó"), Map.entry("ABRIR_CAJA", "Apertura de caja"),
            Map.entry("CIERRE_CAJA", "Cierre de caja"), Map.entry("ASIGNAR", "Asignar"), Map.entry("TOMAR", "Tomar"),
            Map.entry("INICIAR", "Iniciar"), Map.entry("TERMINAR", "Terminar"), Map.entry("EXPORTAR_EXCEL", "Exportar a Excel"),
            Map.entry("EXPORTAR_PDF", "Exportar a PDF"), Map.entry("CAMBIAR_ESTADO", "Cambiar estado"),
            Map.entry("CAMBIAR_CLAVE", "Cambiar contraseña"));

    /** Nombre legible de la tabla afectada: "reservacion_salon" → "Evento". */
    public String getTablaTexto() {
        if (tabla == null) return "—";
        return TABLAS.getOrDefault(tabla, legible(tabla));
    }

    /** Nombre legible de la acción: "NO_SE_PRESENTO" → "No se presentó". */
    public String getAccionTexto() {
        return textoAccion(accion);
    }

    public static String textoAccion(String codigo) {
        if (codigo == null) return "";
        return ACCIONES.getOrDefault(codigo, legible(codigo));
    }

    private static String legible(String codigo) {
        String t = codigo.replace('_', ' ').toLowerCase();
        return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    /** Acciones que el gerente debe revisar con atención. */
    public boolean isCritica() {
        return accion != null && (accion.startsWith("CANCELAR") || accion.startsWith("ANULAR") || accion.startsWith("ELIMINAR")
                || accion.equals("LOGIN_FALLIDO") || accion.equals("CIERRE_CAJA"));
    }

    public long getId() { return id; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getUsuario() { return usuario; }
    public String getNombreUsuario() { return nombreUsuario; }
    public String getAccion() { return accion; }
    public String getTabla() { return tabla; }
    public Integer getIdRegistro() { return idRegistro; }
    public String getDetalle() { return detalle; }
}
