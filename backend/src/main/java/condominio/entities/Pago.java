package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Módulo 3 · Paso 3: abono a un recibo con su comprobante.
 * EN_REVISION (lo registró el residente) -> VALIDADO (descuenta del saldo) o RECHAZADO (con motivo).
 */
@Entity
@Table(name = "pago")
public class Pago implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_recibo", nullable = false)
    private Cuota recibo;

    /** Quién pagó (opcional). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_persona")
    private Residente persona;

    @NotNull(message = "Fecha de pago es obligatoria")
    @PastOrPresent(message = "Fecha de pago: no puede ser futura")
    @Column(nullable = false)
    private LocalDateTime fechaPago = LocalDateTime.now().withSecond(0).withNano(0);

    @NotNull(message = "Monto es obligatorio")
    @DecimalMin(value = "0.01", message = "Monto: debe ser al menos 0.01")
    @DecimalMax(value = "9999999", message = "Monto: máximo 9 999 999")
    @Digits(integer = 8, fraction = 2, message = "Monto: hasta 2 decimales")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    @NotBlank(message = "Método de pago es obligatorio")
    @Pattern(regexp = "^(EFECTIVO|TRANSFERENCIA|DEPOSITO|TARJETA|YAPE_PLIN)$",
            message = "Método de pago: EFECTIVO, TRANSFERENCIA, DEPOSITO, TARJETA o YAPE_PLIN")
    @Column(nullable = false, length = 15)
    private String metodoPago;

    @Size(max = 30, message = "N.º de operación: máximo 30 caracteres")
    @Pattern(regexp = Reglas.OPERACION, message = "N.º de operación: de 4 a 30 letras mayúsculas, números o guiones")
    @Column(length = 30)
    private String nroOperacion;

    /** Nombre del archivo subido (imagen o PDF). Se llena con POST /api/pagos/{id}/comprobante. */
    @Column(length = 150)
    private String comprobante;

    @Convert(converter = CodigosEstado.Pago.class)
    @Column(nullable = false)
    private String estado = "EN_REVISION";

    private LocalDateTime fechaValidacion;

    @Size(max = 200, message = "Observación: máximo 200 caracteres")
    @Column(length = 200)
    private String observacion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Cuota getRecibo() { return recibo; }
    public void setRecibo(Cuota recibo) { this.recibo = recibo; }
    public Residente getPersona() { return persona; }
    public void setPersona(Residente persona) { this.persona = persona; }
    public LocalDateTime getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDateTime fechaPago) { this.fechaPago = fechaPago; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }
    public String getNroOperacion() { return nroOperacion; }
    public void setNroOperacion(String nroOperacion) { this.nroOperacion = nroOperacion; }
    public String getComprobante() { return comprobante; }
    public void setComprobante(String comprobante) { this.comprobante = comprobante; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public LocalDateTime getFechaValidacion() { return fechaValidacion; }
    public void setFechaValidacion(LocalDateTime fechaValidacion) { this.fechaValidacion = fechaValidacion; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
}
