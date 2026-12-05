package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;

/** Datos del formulario de usuarios (RF-02). La contraseña se valida en el servicio. */
public class UsuarioForm {

    private Integer id;

    @NotBlank(message = "El usuario es obligatorio.")
    @Size(min = 3, max = 40, message = "El usuario debe tener entre 3 y 40 caracteres.")
    @Pattern(regexp = "^[a-zA-Z0-9._-]*$", message = "Use solo letras, números, punto, guion o guion bajo, sin espacios.")
    private String username;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres.")
    @Pattern(regexp = "^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ .'-]*$", message = "El nombre solo puede tener letras y espacios.")
    private String nombreCompleto;

    @Email(message = "Escriba un correo válido.")
    @Size(max = 100, message = "El correo no puede pasar de 100 caracteres.")
    private String correo;

    @NotNull(message = "Seleccione el rol.")
    private Integer idRol;

    private String password;
    private String confirmarPassword;
    private boolean activo = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public Integer getIdRol() { return idRol; }
    public void setIdRol(Integer idRol) { this.idRol = idRol; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmarPassword() { return confirmarPassword; }
    public void setConfirmarPassword(String confirmarPassword) { this.confirmarPassword = confirmarPassword; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
