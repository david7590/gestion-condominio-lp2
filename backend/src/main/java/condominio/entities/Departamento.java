package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import org.hibernate.annotations.Formula;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Módulo 1 · Estructura: departamento, casa, local, estacionamiento o depósito.
 * La alícuota (% de participación) define cuánto paga de los gastos comunes.
 */
@org.hibernate.annotations.DynamicUpdate
@Entity
@Table(name = "unidad", uniqueConstraints = @UniqueConstraint(columnNames = {"id_bloque", "numero"}))
public class Departamento implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_bloque", nullable = false)
    private Bloque bloque;

    @NotBlank(message = "Número es obligatorio")
    @Size(max = 10, message = "Número: máximo 10 caracteres")
    @Pattern(regexp = Reglas.CODIGO, message = "Número: solo letras mayúsculas, números y guion (ej.: 101, E-12)")
    @Column(nullable = false, length = 10)
    private String numero;

    @Min(value = -5, message = "Piso: mínimo -5 (sótanos)")
    @Max(value = 99, message = "Piso: máximo 99")
    private Integer piso;

    @NotBlank(message = "Tipo es obligatorio")
    @Pattern(regexp = "^(DEPARTAMENTO|CASA|LOCAL|ESTACIONAMIENTO|DEPOSITO|HABITACION)$",
            message = "Selecciona un tipo de unidad válido")
    @Column(nullable = false, length = 15)
    private String tipo;

    @NotNull(message = "Área (m²) es obligatoria")
    @DecimalMin(value = "0.01", message = "Área: debe ser mayor que 0")
    @DecimalMax(value = "99999", message = "Área: máximo 99 999 m²")
    @Digits(integer = 6, fraction = 2, message = "Área: hasta 2 decimales")
    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal areaM2;

    /** Si se deja vacía, el sistema la calcula según los m² (ver UnidadService). */
    @DecimalMin(value = "0.0001", message = "Alícuota: debe ser mayor que 0 (o déjela vacía para calcularla por m²)")
    @DecimalMax(value = "100", message = "Alícuota: máximo 100 %")
    @Digits(integer = 3, fraction = 4, message = "Alícuota: hasta 4 decimales")
    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal alicuota;

    @NotBlank(message = "Estado es obligatorio")
    @Pattern(regexp = "^(OCUPADA|DESOCUPADA|EN_REMODELACION)$", message = "Estado: OCUPADA, DESOCUPADA o EN_REMODELACION")
    @Convert(converter = CodigosEstado.Unidad.class)
    @Column(nullable = false)
    private String estado = "DESOCUPADA";

    @DecimalMin("0.01")
    @Digits(integer = 8, fraction = 2)
    @Column(precision = 10, scale = 2)
    private BigDecimal precio;

    @NotNull @Min(1) @Max(2)
    @Column(nullable = false)
    private Byte estadoLimpieza = 2;
    @Column(nullable = false)
    private Boolean proyectada;

    @Min(1) @Max(999)
    private Integer capacidad;

    @Size(max = 500)
    @Column(length = 500)
    private String descripcion;

    @Formula("(CASE WHEN estado = 3 THEN 3 WHEN EXISTS (SELECT 1 FROM unidad_persona v "
            + "WHERE v.id_unidad = id AND v.fecha_fin IS NULL AND v.reside = 1) THEN 2 ELSE estado END)")
    private Integer disponibilidad;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean mora;

    @OneToMany(mappedBy = "unidad")
    private java.util.List<Cuota> cuotas = new java.util.ArrayList<>();

    public boolean isMora() { return mora; }
    public void setMora(boolean mora) { this.mora = mora; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Bloque getBloque() { return bloque; }
    public void setBloque(Bloque bloque) { this.bloque = bloque; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Integer getPiso() { return piso; }
    public void setPiso(Integer piso) { this.piso = piso; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public BigDecimal getAreaM2() { return areaM2; }
    public void setAreaM2(BigDecimal areaM2) { this.areaM2 = areaM2; }
    public BigDecimal getAlicuota() { return alicuota; }
    public void setAlicuota(BigDecimal alicuota) { this.alicuota = alicuota; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public Byte getEstadoLimpieza() { return estadoLimpieza; }
    public void setEstadoLimpieza(Byte estadoLimpieza) { this.estadoLimpieza = estadoLimpieza; }
    public Boolean getProyectada() { return proyectada; }
    public void setProyectada(Boolean proyectada) { this.proyectada = proyectada; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Integer getDisponibilidad() { return disponibilidad; }
}
