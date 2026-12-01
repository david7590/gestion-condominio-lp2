package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Módulo 4 · Operación: personal del condominio. */
@Entity
@Table(name = "empleado")
public class Empleado implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_condominio", nullable = false)
    private Condominio condominio;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_persona", nullable = false)
    private Residente persona;

    @NotBlank(message = "Cargo es obligatorio")
    @Size(max = 50, message = "Cargo: máximo 50 caracteres")
    @Pattern(regexp = Reglas.NOMBRE, message = "Cargo: " + Reglas.MSG_NOMBRE)
    @Column(nullable = false, length = 50)
    private String cargo;

    @NotBlank(message = "Turno es obligatorio")
    @Pattern(regexp = "^(MANANA|TARDE|NOCHE|ROTATIVO)$", message = "Turno: MANANA, TARDE, NOCHE o ROTATIVO")
    @Column(nullable = false, length = 10)
    private String turno = "MANANA";

    @NotNull(message = "Fecha de contratación es obligatoria")
    @PastOrPresent(message = "Fecha de contratación: no puede ser futura")
    @Column(nullable = false)
    private LocalDate fechaContratacion;

    @NotNull(message = "Sueldo es obligatorio")
    @DecimalMin(value = "0.00", message = "Sueldo: no puede ser negativo")
    @DecimalMax(value = "999999", message = "Sueldo: máximo 999 999")
    @Digits(integer = 8, fraction = 2)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal sueldo;

    @NotBlank(message = "Estado es obligatorio")
    @Pattern(regexp = "^(ACTIVO|INACTIVO)$", message = "Estado: ACTIVO o INACTIVO")
    @Convert(converter = CodigosEstado.Empleado.class)
    @Column(nullable = false)
    private String estado = "ACTIVO";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Condominio getCondominio() { return condominio; }
    public void setCondominio(Condominio condominio) { this.condominio = condominio; }
    public Residente getPersona() { return persona; }
    public void setPersona(Residente persona) { this.persona = persona; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
    public String getTurno() { return turno; }
    public void setTurno(String turno) { this.turno = turno; }
    public LocalDate getFechaContratacion() { return fechaContratacion; }
    public void setFechaContratacion(LocalDate fechaContratacion) { this.fechaContratacion = fechaContratacion; }
    public BigDecimal getSueldo() { return sueldo; }
    public void setSueldo(BigDecimal sueldo) { this.sueldo = sueldo; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
