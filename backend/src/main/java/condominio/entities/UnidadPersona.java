package condominio.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

/**
 * Módulo 2 · Relación unidad-persona: quién es PROPIETARIO, INQUILINO o FAMILIAR de una unidad.
 * Sin fecha de fin el vínculo está vigente; con fecha de fin es historial.
 */
@Entity
@Table(name = "unidad_persona")
@JsonIgnoreProperties("porcentajePropiedad")
public class UnidadPersona implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_unidad", nullable = false)
    private Departamento unidad;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_persona", nullable = false)
    private Residente persona;

    @NotBlank(message = "Rol es obligatorio")
    @Pattern(regexp = "^(PROPIETARIO|INQUILINO|FAMILIAR)$", message = "Rol: PROPIETARIO, INQUILINO o FAMILIAR")
    @Column(nullable = false, length = 12)
    private String rol;

    @NotNull(message = "Indique si reside en la unidad")
    @Column(nullable = false)
    private Boolean reside = true;

    @NotNull(message = "Indique si es responsable de pago")
    @Column(name = "responsable_pago", nullable = false)
    private Boolean responsablePago = false;

    @NotNull(message = "Fecha de inicio es obligatoria")
    @PastOrPresent(message = "Fecha de inicio: no puede ser futura")
    @Column(nullable = false)
    private LocalDate fechaInicio;

    private LocalDate fechaFin;


    @Size(max = 200, message = "Observación: máximo 200 caracteres")
    @Column(length = 200)
    private String observacion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Departamento getUnidad() { return unidad; }
    public void setUnidad(Departamento unidad) { this.unidad = unidad; }
    public Residente getPersona() { return persona; }
    public void setPersona(Residente persona) { this.persona = persona; }
    public String getRol() { return rol; }
    public void setRol(String rol) { this.rol = rol; }
    public Boolean getReside() { return reside; }
    public void setReside(Boolean reside) { this.reside = reside; }
    public Boolean getResponsablePago() { return responsablePago; }
    public void setResponsablePago(Boolean responsablePago) { this.responsablePago = responsablePago; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    /** Vigente = sin fecha de fin. No es una columna: se deduce. */
    public boolean getActivo() { return fechaFin == null; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
}
