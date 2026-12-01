package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/** Módulo 3 · Empresa que emite las facturas de los gastos. */
@Entity
@Table(name = "proveedor")
public class Proveedor implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Servicio principal que brinda (opcional). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_categoria")
    private CategoriaGasto categoria;

    @NotBlank(message = "Razón social es obligatoria")
    @Size(max = 150, message = "Razón social: máximo 150 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Razón social: " + Reglas.MSG_TEXTO)
    @Column(nullable = false, length = 150)
    private String razonSocial;

    @NotBlank(message = "RUC es obligatorio")
    @Pattern(regexp = Reglas.RUC, message = Reglas.MSG_RUC)
    @Column(nullable = false, length = 11, unique = true)
    private String ruc;

    @Size(max = 100, message = "Contacto: máximo 100 caracteres")
    @Pattern(regexp = Reglas.NOMBRE, message = "Contacto: " + Reglas.MSG_NOMBRE)
    @Column(length = 100)
    private String contacto;

    @Pattern(regexp = Reglas.TELEFONO, message = Reglas.MSG_TELEFONO)
    @Column(length = 15)
    private String telefono;

    @Pattern(regexp = Reglas.CORREO, message = Reglas.MSG_CORREO)
    @Size(max = 100)
    @Column(length = 100)
    private String correo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CategoriaGasto getCategoria() { return categoria; }
    public void setCategoria(CategoriaGasto categoria) { this.categoria = categoria; }
    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public String getRuc() { return ruc; }
    public void setRuc(String ruc) { this.ruc = ruc; }
    public String getContacto() { return contacto; }
    public void setContacto(String contacto) { this.contacto = contacto; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
}
