package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Módulo 3 · Paso 1: factura del mes que paga la administración. */
@Entity
@Table(name = "gasto")
public class Gasto implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_periodo", nullable = false)
    private Periodo periodo;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_categoria", nullable = false)
    private CategoriaGasto categoria;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_proveedor")
    private Proveedor proveedor;

    @NotBlank(message = "Descripción es obligatoria")
    @Size(max = 150, message = "Descripción: máximo 150 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Descripción: " + Reglas.MSG_TEXTO)
    @Column(nullable = false, length = 150)
    private String descripcion;

    @Size(max = 20, message = "N.º de factura: máximo 20 caracteres")
    @Pattern(regexp = Reglas.FACTURA, message = "N.º de factura: formato serie-número, ej.: F001-000123")
    @Column(length = 20)
    private String nroFactura;

    @NotNull(message = "Fecha de emisión es obligatoria")
    @PastOrPresent(message = "Fecha de emisión: no puede ser futura")
    @Column(nullable = false)
    private LocalDate fechaEmision;

    @NotNull(message = "Monto es obligatorio")
    @DecimalMin(value = "0.01", message = "Monto: debe ser al menos 0.01")
    @DecimalMax(value = "9999999", message = "Monto: máximo 9 999 999")
    @Digits(integer = 8, fraction = 2, message = "Monto: hasta 2 decimales")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Periodo getPeriodo() { return periodo; }
    public void setPeriodo(Periodo periodo) { this.periodo = periodo; }
    public CategoriaGasto getCategoria() { return categoria; }
    public void setCategoria(CategoriaGasto categoria) { this.categoria = categoria; }
    public Proveedor getProveedor() { return proveedor; }
    public void setProveedor(Proveedor proveedor) { this.proveedor = proveedor; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getNroFactura() { return nroFactura; }
    public void setNroFactura(String nroFactura) { this.nroFactura = nroFactura; }
    public LocalDate getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDate fechaEmision) { this.fechaEmision = fechaEmision; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
}
