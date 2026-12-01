package condominio.services;

import condominio.exception.RecursoNoEncontradoException;
import condominio.entities.Entidad;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Operaciones CRUD comunes a todos los módulos.
 * Cada servicio solo implementa sus reglas en {@link #preparar} (antes de guardar)
 * y {@link #antesDeEliminar}.
 */
public abstract class CrudService<T extends Entidad> {

    protected final JpaRepository<T, Long> repo;
    private final String nombre;

    protected CrudService(JpaRepository<T, Long> repo, String nombre) {
        this.repo = repo;
        this.nombre = nombre;
    }

    public List<T> listar() {
        return repo.findAll();
    }

    public T buscarPorId(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new RecursoNoEncontradoException(nombre + " con id " + id + " no existe"));
    }

    @Transactional
    public T guardar(T e) {
        T anterior = e.getId() == null ? null : buscarPorId(e.getId());
        preparar(e, anterior);
        return repo.saveAndFlush(e);
    }

    @Transactional
    public void eliminar(Long id) {
        T e = buscarPorId(id);
        antesDeEliminar(e);
        repo.delete(e);
        repo.flush();
    }

    /**
     * Resuelve las referencias y valida las reglas de negocio.
     * @param anterior el registro tal como está en la BD (null si es nuevo)
     */
    protected void preparar(T e, T anterior) {
    }

    protected void antesDeEliminar(T e) {
    }

    /** Convierte una referencia {"id": n} del JSON en la entidad real (o error 404 si no existe). */
    protected static <R extends Entidad> R referencia(JpaRepository<R, Long> repo, R ref, String campo,
                                                      boolean obligatorio) {
        if (ref == null || ref.getId() == null) {
            if (obligatorio) {
                throw new IllegalArgumentException("Debe seleccionar: " + campo);
            }
            return null;
        }
        return repo.findById(ref.getId()).orElseThrow(() ->
                new RecursoNoEncontradoException("El valor indicado para " + campo + " no existe"));
    }
}
