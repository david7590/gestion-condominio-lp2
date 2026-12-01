package condominio.entities;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Módulo 3 · Paso 2: deuda mensual de una unidad. Lo genera el sistema al liquidar el periodo.
 * total = subtotal + mora · saldo = total - monto pagado (solo pagos VALIDADOS).
 */
@Entity
@Table(name = "recibo", uniqueConstraints = @UniqueConstraint(columnNames = {"id_periodo", "id_unidad"}))
public class Cuota implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_periodo", nullable = false)
    private Periodo periodo;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_unidad", nullable = false)
    private Departamento unidad;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_responsable")
    private Residente responsable;

    @Column(nullable = false, length = 20, unique = true)
    private String nroRecibo;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal alicuotaAplicada;

    @Column(nullable = false)
    private LocalDate fechaEmision;

    @Column(nullable = false)
    private LocalDate fechaVencimiento;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal mora = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montoPagado = BigDecimal.ZERO;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal saldo = BigDecimal.ZERO;

    @Convert(converter = CodigosEstado.Recibo.class)
    @Column(nullable = false)
    private String estado = "PENDIENTE";

    private LocalDate fechaPago;

    @OneToMany(mappedBy = "recibo")
    private java.util.List<Pago> pagos = new java.util.ArrayList<>();

    public LocalDate getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDate fechaPago) { this.fechaPago = fechaPago; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Periodo getPeriodo() { return periodo; }
    public void setPeriodo(Periodo periodo) { this.periodo = periodo; }
    public Departamento getUnidad() { return unidad; }
    public void setUnidad(Departamento unidad) { this.unidad = unidad; }
    public Residente getResponsable() { return responsable; }
    public void setResponsable(Residente responsable) { this.responsable = responsable; }
    public String getNroRecibo() { return nroRecibo; }
    public void setNroRecibo(String nroRecibo) { this.nroRecibo = nroRecibo; }
    public BigDecimal getAlicuotaAplicada() { return alicuotaAplicada; }
    public void setAlicuotaAplicada(BigDecimal alicuotaAplicada) { this.alicuotaAplicada = alicuotaAplicada; }
    public LocalDate getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDate fechaEmision) { this.fechaEmision = fechaEmision; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getMora() { return mora; }
    public void setMora(BigDecimal mora) { this.mora = mora; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public BigDecimal getMontoPagado() { return montoPagado; }
    public void setMontoPagado(BigDecimal montoPagado) { this.montoPagado = montoPagado; }
    public BigDecimal getSaldo() { return saldo; }
    public void setSaldo(BigDecimal saldo) { this.saldo = saldo; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
