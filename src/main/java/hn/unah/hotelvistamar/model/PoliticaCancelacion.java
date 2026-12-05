package hn.unah.hotelvistamar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Reglas de reembolso según los días de anticipación (RF-16, RF-31). */
@Entity
@Table(name = "politica_cancelacion")
public class PoliticaCancelacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_politica")
    private Integer id;

    @Column(name = "aplica_a", nullable = false)
    private String aplicaA;

    @Column(name = "dias_min_anticipacion", nullable = false)
    private Integer diasMinAnticipacion;

    @Column(name = "porcentaje_reembolso", nullable = false, precision = 5, scale = 2)
    private BigDecimal porcentajeReembolso;

    @Column(name = "descripcion", nullable = false)
    private String descripcion;

    @Column(name = "activo", nullable = false)
    private Boolean activo = Boolean.TRUE;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getAplicaA() { return aplicaA; }
    public void setAplicaA(String aplicaA) { this.aplicaA = aplicaA; }
    public Integer getDiasMinAnticipacion() { return diasMinAnticipacion; }
    public void setDiasMinAnticipacion(Integer diasMinAnticipacion) { this.diasMinAnticipacion = diasMinAnticipacion; }
    public BigDecimal getPorcentajeReembolso() { return porcentajeReembolso; }
    public void setPorcentajeReembolso(BigDecimal porcentajeReembolso) { this.porcentajeReembolso = porcentajeReembolso; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }
}
