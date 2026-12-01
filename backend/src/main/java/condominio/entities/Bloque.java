package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/** Módulo 1 · Estructura: torre, manzana, bloque o sector dentro de un condominio. */
@Entity
@Table(name = "bloque", uniqueConstraints = @UniqueConstraint(columnNames = {"id_condominio", "nombre"}))
public class Bloque implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_condominio", nullable = false)
    private Condominio condominio;

    @NotBlank(message = "Nombre es obligatorio")
    @Size(max = 40, message = "Nombre: máximo 40 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Nombre: " + Reglas.MSG_TEXTO)
    @Column(nullable = false, length = 40)
    private String nombre;

    @NotBlank(message = "Tipo es obligatorio")
    @Pattern(regexp = "^(TORRE|MANZANA|BLOQUE|SECTOR)$", message = "Tipo: TORRE, MANZANA, BLOQUE o SECTOR")
    @Column(nullable = false, length = 10)
    private String tipo = "TORRE";

    @Min(value = 1, message = "N.º de pisos: mínimo 1")
    @Max(value = 99, message = "N.º de pisos: máximo 99")
    private Integer nroPisos;

    @Size(max = 200, message = "Descripción: máximo 200 caracteres")
    @Column(length = 200)
    private String descripcion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Condominio getCondominio() { return condominio; }
    public void setCondominio(Condominio condominio) { this.condominio = condominio; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Integer getNroPisos() { return nroPisos; }
    public void setNroPisos(Integer nroPisos) { this.nroPisos = nroPisos; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
}
