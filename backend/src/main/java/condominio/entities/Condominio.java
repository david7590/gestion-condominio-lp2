package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Módulo 1 · Estructura: datos generales, fiscales, de la administración y reglas de cobro. */
@Entity
@Table(name = "condominio")
public class Condominio implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Nombre es obligatorio")
    @Size(max = 100, message = "Nombre: máximo 100 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Nombre: " + Reglas.MSG_TEXTO)
    @Column(nullable = false, length = 100)
    private String nombre;

    @NotBlank(message = "RUC es obligatorio")
    @Pattern(regexp = Reglas.RUC, message = Reglas.MSG_RUC)
    @Column(nullable = false, length = 11, unique = true)
    private String ruc;

    @NotBlank(message = "Dirección es obligatoria")
    @Size(max = 200, message = "Dirección: máximo 200 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Dirección: " + Reglas.MSG_TEXTO)
    @Column(nullable = false, length = 200)
    private String direccion;

    @Size(max = 60, message = "Distrito: máximo 60 caracteres")
    @Pattern(regexp = Reglas.NOMBRE, message = "Distrito: " + Reglas.MSG_NOMBRE)
    @Column(length = 60)
    private String distrito;

    @Pattern(regexp = Reglas.TELEFONO, message = Reglas.MSG_TELEFONO)
    @Column(length = 15)
    private String telefono;

    @Pattern(regexp = Reglas.CORREO, message = Reglas.MSG_CORREO)
    @Size(max = 100)
    @Column(length = 100)
    private String correo;

    // ---- Administración ----
    @NotBlank(message = "Administrador es obligatorio")
    @Size(max = 120, message = "Administrador: máximo 120 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Administrador: " + Reglas.MSG_TEXTO)
    @Column(nullable = false, length = 120)
    private String administrador;

    @Pattern(regexp = Reglas.TELEFONO, message = "Teléfono de la administración: solo números, de 7 a 9 dígitos")
    @Column(length = 15)
    private String telefonoAdmin;

    @Pattern(regexp = Reglas.CORREO, message = Reglas.MSG_CORREO)
    @Size(max = 100)
    @Column(length = 100)
    private String correoAdmin;

    @Size(max = 60, message = "Banco: máximo 60 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Banco: " + Reglas.MSG_TEXTO)
    @Column(length = 60)
    private String banco;

    @Size(max = 30, message = "N.º de cuenta: máximo 30 caracteres")
    @Pattern(regexp = Reglas.CUENTA, message = "N.º de cuenta: solo números y guiones, de 10 a 30 caracteres")
    @Column(length = 30)
    private String nroCuenta;

    // ---- Reglas de cobro ----
    @NotNull(message = "Día de vencimiento es obligatorio")
    @Min(value = 1, message = "Día de vencimiento: entre 1 y 28")
    @Max(value = 28, message = "Día de vencimiento: entre 1 y 28")
    @Column(nullable = false)
    private Integer diaVencimiento = 15;

    @NotNull(message = "Tasa de mora es obligatoria")
    @DecimalMin(value = "0.00", message = "Tasa de mora: no puede ser negativa")
    @DecimalMax(value = "10.00", message = "Tasa de mora: máximo 10 %")
    @Digits(integer = 3, fraction = 2)
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal tasaMora = new BigDecimal("1.00");

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Column(name = "dias_gracia", insertable = false, updatable = false)
    private Byte diasGracia;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getRuc() { return ruc; }
    public void setRuc(String ruc) { this.ruc = ruc; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public String getDistrito() { return distrito; }
    public void setDistrito(String distrito) { this.distrito = distrito; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getAdministrador() { return administrador; }
    public void setAdministrador(String administrador) { this.administrador = administrador; }
    public String getTelefonoAdmin() { return telefonoAdmin; }
    public void setTelefonoAdmin(String telefonoAdmin) { this.telefonoAdmin = telefonoAdmin; }
    public String getCorreoAdmin() { return correoAdmin; }
    public void setCorreoAdmin(String correoAdmin) { this.correoAdmin = correoAdmin; }
    public String getBanco() { return banco; }
    public void setBanco(String banco) { this.banco = banco; }
    public String getNroCuenta() { return nroCuenta; }
    public void setNroCuenta(String nroCuenta) { this.nroCuenta = nroCuenta; }
    public Integer getDiaVencimiento() { return diaVencimiento; }
    public void setDiaVencimiento(Integer diaVencimiento) { this.diaVencimiento = diaVencimiento; }
    public BigDecimal getTasaMora() { return tasaMora; }
    public void setTasaMora(BigDecimal tasaMora) { this.tasaMora = tasaMora; }
    public int getDiasGracia() { return diasGracia == null ? 0 : diasGracia; }
}
