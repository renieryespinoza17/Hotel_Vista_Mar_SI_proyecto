package hn.unah.hotelvistamar.dto;

import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Autorización de impresión (CAI) del SAR. Los datos se transcriben tal como vienen en el documento oficial;
 * el hotel no elige el rango.
 */
public class CaiForm {

    private Integer id;

    @NotBlank(message = "El número de CAI es obligatorio.")
    @Pattern(regexp = "^[A-Za-z0-9]{6}-[A-Za-z0-9]{6}-[A-Za-z0-9]{6}-[A-Za-z0-9]{6}-[A-Za-z0-9]{6}-[A-Za-z0-9]{2}$",
             message = "El código CAI tiene 32 caracteres en el formato XXXXXX-XXXXXX-XXXXXX-XXXXXX-XXXXXX-XX.")
    private String numeroCai;

    @NotBlank(message = "El prefijo es obligatorio.")
    @Pattern(regexp = "^\\d{3}-\\d{3}-\\d{2}-?$",
             message = "El prefijo tiene 8 dígitos con el formato 000-001-01 (establecimiento, punto de emisión y tipo de documento).")
    private String prefijo;

    @NotNull(message = "El número inicial es obligatorio.")
    @Min(value = 1, message = "El número inicial debe ser mayor que cero.")
    @Max(value = 99999999, message = "El número máximo es 99999999.")
    private Integer correlativoInicial;

    @NotNull(message = "El número final es obligatorio.")
    @Min(value = 1, message = "El número final debe ser mayor que cero.")
    @Max(value = 99999999, message = "El número máximo es 99999999.")
    private Integer correlativoFinal;

    @NotNull(message = "La fecha límite es obligatoria.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaLimite;

    private boolean activo = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNumeroCai() { return numeroCai; }
    public void setNumeroCai(String numeroCai) { this.numeroCai = numeroCai; }
    public String getPrefijo() { return prefijo; }
    public void setPrefijo(String prefijo) { this.prefijo = prefijo; }
    public Integer getCorrelativoInicial() { return correlativoInicial; }
    public void setCorrelativoInicial(Integer correlativoInicial) { this.correlativoInicial = correlativoInicial; }
    public Integer getCorrelativoFinal() { return correlativoFinal; }
    public void setCorrelativoFinal(Integer correlativoFinal) { this.correlativoFinal = correlativoFinal; }
    public LocalDate getFechaLimite() { return fechaLimite; }
    public void setFechaLimite(LocalDate fechaLimite) { this.fechaLimite = fechaLimite; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
