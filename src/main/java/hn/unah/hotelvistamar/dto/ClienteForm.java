package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;

/** Datos del formulario de clientes (RF-04). */
public class ClienteForm {

    private Integer id;

    @NotNull(message = "Seleccione el tipo de documento.")
    private Integer idTipoDoc;

    @NotBlank(message = "El número de documento es obligatorio.")
    @Size(max = 20, message = "El documento no puede pasar de 20 caracteres.")
    private String numeroDocumento;

    @NotNull(message = "Seleccione la nacionalidad.")
    private Integer idPais;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 60, message = "El nombre no puede pasar de 60 caracteres.")
    @Pattern(regexp = "^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ .'-]*$", message = "El nombre solo puede tener letras y espacios.")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio.")
    @Size(max = 60, message = "El apellido no puede pasar de 60 caracteres.")
    @Pattern(regexp = "^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ .'-]*$", message = "El apellido solo puede tener letras y espacios.")
    private String apellido;

    @NotBlank(message = "El teléfono es obligatorio.")
    @Pattern(regexp = "^\\+?[0-9 ()-]{8,20}$", message = "Escriba un teléfono válido, por ejemplo 9876-5432 o +503 7012-3344.")
    private String telefono;

    @Email(message = "Escriba un correo válido.")
    @Size(max = 100, message = "El correo no puede pasar de 100 caracteres.")
    private String correo;

    @Pattern(regexp = "^$|^\\d{14}$", message = "El RTN debe tener 14 dígitos, sin guiones.")
    private String rtn;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getIdTipoDoc() { return idTipoDoc; }
    public void setIdTipoDoc(Integer idTipoDoc) { this.idTipoDoc = idTipoDoc; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public void setNumeroDocumento(String numeroDocumento) { this.numeroDocumento = numeroDocumento; }
    public Integer getIdPais() { return idPais; }
    public void setIdPais(Integer idPais) { this.idPais = idPais; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getRtn() { return rtn; }
    public void setRtn(String rtn) { this.rtn = rtn; }
}
