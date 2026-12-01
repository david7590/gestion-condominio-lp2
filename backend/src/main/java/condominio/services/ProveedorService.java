package condominio.services;

import condominio.entities.Proveedor;
import condominio.repositories.CategoriaGastoRepository;
import condominio.repositories.ProveedorRepository;
import org.springframework.stereotype.Service;

@Service
public class ProveedorService extends CrudService<Proveedor> {

    private final CategoriaGastoRepository categoriaRepo;

    public ProveedorService(ProveedorRepository repo, CategoriaGastoRepository categoriaRepo) {
        super(repo, "Proveedor");
        this.categoriaRepo = categoriaRepo;
    }

    @Override
    protected void preparar(Proveedor e, Proveedor anterior) {
        e.setCategoria(referencia(categoriaRepo, e.getCategoria(), "categoría", false));
    }
}
