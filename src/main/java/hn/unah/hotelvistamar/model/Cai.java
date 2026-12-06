package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/** Autorización de impresión del SAR con su rango de facturas (RF-30). */
@Entity
@Table(name = "cai")
public class Cai {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cai")
    private Integer id;

    @Column(name = "numero_cai", nullable = false)
    private String numeroCai;

    @Column(name = "prefijo", nullable = false)
    private String prefijo;

    @Column(name = "correlativo_inicial", nullable = false)
    private Integer correlativoInicial;

    @Column(name = "correlativo_final", nullable = false)
    private Integer correlativoFinal;

    @Column(name = "correlativo_actual", nullable = false)
    private Integer correlativoActual;

    @Column(name = "fecha_limite", nullable = false)
    private LocalDate fechaLimite;

    @Column(name = "activo", nullable = false)
    private Boolean activo = Boolean.TRUE;

    /** true si vence en menos de 30 días (o ya venció): el sistema avisa al gerente. */
    public boolean proximoAVencer() {
        return fechaLimite.isBefore(LocalDate.now().plusDays(30));
    }

    /** Números de factura que todavía se pueden emitir. */
    public int disponibles() {
        return correlativoFinal - correlativoActual;
    }

    /** Facturas ya emitidas con este CAI. */
    public int getUsados() {
        return correlativoActual - correlativoInicial + 1;
    }

    /** Total de números autorizados por el SAR. */
    public int getAutorizados() {
        return correlativoFinal - correlativoInicial + 1;
    }

    /** Un CAI solo se puede corregir mientras no tenga facturas emitidas. */
    public boolean isEditable() {
        return getUsados() <= 0;
    }

    /** Se puede facturar con él: activo, sin vencer y con números disponibles. */
    public boolean isVigente() {
        return Boolean.TRUE.equals(activo) && !fechaLimite.isBefore(LocalDate.now()) && disponibles() > 0;
    }

    /** Prefijo sin el guion final, como aparece en el documento del SAR: 000-001-01. */
    public String getPuntoEmision() {
        return prefijo == null ? "" : prefijo.replaceAll("-$", "");
    }

    /** Rango legible: 000-001-01-00000001 al 000-001-01-00005000. */
    public String rango() {
        return prefijo + String.format("%08d", correlativoInicial) + " al " + prefijo + String.format("%08d", correlativoFinal);
    }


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
    public Integer getCorrelativoActual() { return correlativoActual; }
    public void setCorrelativoActual(Integer correlativoActual) { this.correlativoActual = correlativoActual; }
    public LocalDate getFechaLimite() { return fechaLimite; }
    public void setFechaLimite(LocalDate fechaLimite) { this.fechaLimite = fechaLimite; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}
