package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Módulo 3 · Mes de cobro de un condominio.
 * ABIERTO: se registran gastos · LIQUIDADO: ya se emitieron los recibos · CERRADO: no se puede revertir.
 */
@Entity
@Table(name = "periodo", uniqueConstraints = @UniqueConstraint(columnNames = {"id_condominio", "anio", "mes"}))
public class Periodo implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_condominio", nullable = false)
    private Condominio condominio;

    @NotNull(message = "Año es obligatorio")
    @Min(value = 2000, message = "Año: desde 2000")
    @Max(value = 2100, message = "Año: hasta 2100")
    @Column(nullable = false)
    private Integer anio;

    @NotNull(message = "Mes es obligatorio")
    @Min(value = 1, message = "Mes: de 1 a 12")
    @Max(value = 12, message = "Mes: de 1 a 12")
    @Column(nullable = false)
    private Integer mes;

    @NotBlank(message = "Método de reparto es obligatorio")
    @Pattern(regexp = "^(ALICUOTA|PARTES_IGUALES)$", message = "Método de reparto: ALICUOTA o PARTES_IGUALES")
    @Column(nullable = false, length = 15)
    private String metodoReparto = "ALICUOTA";

    /** Se llena al liquidar. */
    private LocalDate fechaEmision;

    /** Si no se indica, se usa el día de vencimiento del condominio en el mes siguiente. */
    @Column(nullable = false)
    private LocalDate fechaVencimiento;

    /** Se calcula al liquidar (suma de los gastos del periodo). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalGastos = BigDecimal.ZERO;

    @Convert(converter = CodigosEstado.Periodo.class)
    @Column(nullable = false)
    private String estado = "ABIERTO";

    /** Texto legible, p. ej. "11/2026". */
    public String getEtiqueta() {
        return (mes == null || anio == null) ? "" : String.format("%02d/%d", mes, anio);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Condominio getCondominio() { return condominio; }
    public void setCondominio(Condominio condominio) { this.condominio = condominio; }
    public Integer getAnio() { return anio; }
    public void setAnio(Integer anio) { this.anio = anio; }
    public Integer getMes() { return mes; }
    public void setMes(Integer mes) { this.mes = mes; }
    public String getMetodoReparto() { return metodoReparto; }
    public void setMetodoReparto(String metodoReparto) { this.metodoReparto = metodoReparto; }
    public LocalDate getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDate fechaEmision) { this.fechaEmision = fechaEmision; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public BigDecimal getTotalGastos() { return totalGastos; }
    public void setTotalGastos(BigDecimal totalGastos) { this.totalGastos = totalGastos; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
