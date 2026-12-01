package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

/** Módulo 3 · Tipo de gasto común: luz, agua, vigilancia, limpieza, ascensores... */
@Entity
@Table(name = "categoria_gasto")
public class CategoriaGasto implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Nombre es obligatorio")
    @Size(max = 60, message = "Nombre: máximo 60 caracteres")
    @Pattern(regexp = Reglas.TEXTO, message = "Nombre: " + Reglas.MSG_TEXTO)
    @Column(nullable = false, length = 60, unique = true)
    private String nombre;

    @Size(max = 200, message = "Descripción: máximo 200 caracteres")
    @Column(length = 200)
    private String descripcion;

    @NotNull(message = "Indique si la categoría está activa")
    @Column(nullable = false)
    private Boolean activa = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Boolean getActiva() { return activa; }
    public void setActiva(Boolean activa) { this.activa = activa; }
}
