package hn.unah.hotelvistamar.dto;

import java.time.LocalDateTime;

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
