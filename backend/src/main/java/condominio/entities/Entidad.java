package condominio.entities;

/** Todas las entidades tienen un id numérico (lo usa el controlador REST genérico). */
public interface Entidad {
    Long getId();
    void setId(Long id);
}
