package condominio.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

/** Módulo 3 · Línea del recibo: lo que le toca a la unidad de una categoría de gasto. */
@Entity
@Table(name = "recibo_detalle", uniqueConstraints = @UniqueConstraint(columnNames = {"id_recibo", "id_categoria"}))
public class ReciboDetalle implements Entidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_recibo", nullable = false)
    private Cuota recibo;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "id_categoria", nullable = false)
    private CategoriaGasto categoria;


    /** Gasto total del condominio en esa categoría. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCategoria;

    /** Parte que le toca a la unidad. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal monto;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Cuota getRecibo() { return recibo; }
    public void setRecibo(Cuota recibo) { this.recibo = recibo; }
    public CategoriaGasto getCategoria() { return categoria; }
    public void setCategoria(CategoriaGasto categoria) { this.categoria = categoria; }
    public BigDecimal getTotalCategoria() { return totalCategoria; }
    public void setTotalCategoria(BigDecimal totalCategoria) { this.totalCategoria = totalCategoria; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
}
