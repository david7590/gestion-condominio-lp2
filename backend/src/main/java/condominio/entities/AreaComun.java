package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Módulo 4 · Operación: piscina, salón de eventos, gimnasio... */
@Entity
@Table(name = "area_comun", uniqueConstraints = @UniqueConstraint(columnNames = {"id_condominio", "nombre"}))
public class AreaComun implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_condominio", nullable = false)
    private Condominio condominio;

    @NotBlank(message = "Nombre es obligatorio")
    @Size(max = 80, message = "Nombre: máximo 80 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Nombre: " + Reglas.MSG_TEXTO)
    @Column(nullable = false, length = 80)
    private String nombre;

    @NotNull(message = "Capacidad es obligatoria")
    @Min(value = 1, message = "Capacidad: mínimo 1")
    @Max(value = 10000, message = "Capacidad: máximo 10 000")
    @Column(nullable = false)
    private Integer capacidad;

    @NotNull(message = "Tarifa es obligatoria")
    @DecimalMin(value = "0.00", message = "Tarifa: no puede ser negativa")
    @DecimalMax(value = "99999", message = "Tarifa: máximo 99 999")
    @Digits(integer = 8, fraction = 2)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal tarifa = BigDecimal.ZERO;

    @NotBlank(message = "Estado es obligatorio")
    @Pattern(regexp = "^(ACTIVA|INACTIVA|MANTENIMIENTO)$", message = "Estado: ACTIVA, INACTIVA o MANTENIMIENTO")
    @Convert(converter = CodigosEstado.AreaComun.class)
    @Column(nullable = false)
    private String estado = "ACTIVA";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Condominio getCondominio() { return condominio; }
    public void setCondominio(Condominio condominio) { this.condominio = condominio; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public BigDecimal getTarifa() { return tarifa; }
    public void setTarifa(BigDecimal tarifa) { this.tarifa = tarifa; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
