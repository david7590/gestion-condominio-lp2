package condominio.services;

import condominio.entities.CategoriaGasto;
import condominio.repositories.CategoriaGastoRepository;
import org.springframework.stereotype.Service;

@Service
public class CategoriaGastoService extends CrudService<CategoriaGasto> {

    public CategoriaGastoService(CategoriaGastoRepository repo) {
        super(repo, "Categoría de gasto");
    }
}
