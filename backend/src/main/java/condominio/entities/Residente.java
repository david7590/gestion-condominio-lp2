package condominio.entities;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import org.hibernate.annotations.Formula;
import jakarta.validation.constraints.*;

/** Módulo 2 · Personas: propietarios, inquilinos, familiares, empleados y usuarios del sistema. */
@Entity
@Table(name = "persona", uniqueConstraints = @UniqueConstraint(columnNames = {"tipo_documento", "nro_documento"}))
public class Residente implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Tipo de documento es obligatorio")
    @Size(max = 10)
    @Column(nullable = false, length = 10)
    private String tipoDocumento = "DNI";

    @NotBlank(message = "N.º de documento es obligatorio")
    @Size(max = 15)
    @Column(nullable = false, length = 15)
    private String nroDocumento;

    @NotBlank(message = "Nombres es obligatorio")
    @Size(max = 80, message = "Nombres: máximo 80 caracteres")
    @Pattern(regexp = Reglas.NOMBRE, message = "Nombres: " + Reglas.MSG_NOMBRE)
    @Column(nullable = false, length = 80)
    private String nombres;

    @NotBlank(message = "Apellidos es obligatorio")
    @Size(max = 80, message = "Apellidos: máximo 80 caracteres")
    @Pattern(regexp = Reglas.NOMBRE, message = "Apellidos: " + Reglas.MSG_NOMBRE)
    @Column(length = 80)
    private String apellidos;

    @Pattern(regexp = Reglas.TELEFONO, message = Reglas.MSG_TELEFONO)
    @Column(length = 15)
    private String telefono;

    @Pattern(regexp = Reglas.CORREO, message = Reglas.MSG_CORREO)
    @Size(max = 190)
    @Column(length = 190)
    private String correo;

    @OneToMany(mappedBy = "persona")
    private java.util.List<UnidadPersona> departamentos = new java.util.ArrayList<>();

    /** Cuántas cuentas de usuario usan esta persona (0 o 1). Solo lectura: lo calcula MySQL. */
    @Formula("(SELECT COUNT(*) FROM usuario u WHERE u.id_persona = id)")
    private Integer cuentas;

    /** La persona inicia sesión en el sistema: no se puede eliminar y su correo se cambia desde Mi perfil. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public boolean isTieneCuenta() { return cuentas != null && cuentas > 0; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public String getNroDocumento() { return nroDocumento; }
    public void setNroDocumento(String nroDocumento) { this.nroDocumento = nroDocumento; }
    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
}
