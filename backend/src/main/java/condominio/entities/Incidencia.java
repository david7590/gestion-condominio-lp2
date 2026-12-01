package condominio.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

@Entity
public class Incidencia implements Entidad {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "id_condominio")
    private Condominio condominio;
    @ManyToOne @JoinColumn(name = "id_unidad")
    private Departamento unidad;
    @ManyToOne @JoinColumn(name = "id_gasto")
    private Gasto gasto;
    @NotBlank @Size(max = 100) private String titulo;
    @NotBlank @Size(max = 100) private String ubicacion;
    @NotBlank @Size(max = 500) private String descripcion;
    @Size(max = 100) private String encargado;
    @NotBlank @Pattern(regexp = "BAJA|MEDIA|ALTA") private String prioridad;
    @NotNull @Min(1) @Max(3) private Byte estado = 1;
    private LocalDateTime registrada;
    private LocalDateTime cerrada;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Condominio getCondominio() { return condominio; }
    public void setCondominio(Condominio condominio) { this.condominio = condominio; }
    public Departamento getUnidad() { return unidad; }
    public void setUnidad(Departamento unidad) { this.unidad = unidad; }
    public Gasto getGasto() { return gasto; }
    public void setGasto(Gasto gasto) { this.gasto = gasto; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public String getEncargado() { return encargado; }
    public void setEncargado(String encargado) { this.encargado = encargado; }
    public String getPrioridad() { return prioridad; }
    public void setPrioridad(String prioridad) { this.prioridad = prioridad; }
    public Byte getEstado() { return estado; }
    public void setEstado(Byte estado) { this.estado = estado; }
    public LocalDateTime getRegistrada() { return registrada; }
    public void setRegistrada(LocalDateTime registrada) { this.registrada = registrada; }
    public LocalDateTime getCerrada() { return cerrada; }
    public void setCerrada(LocalDateTime cerrada) { this.cerrada = cerrada; }
}
