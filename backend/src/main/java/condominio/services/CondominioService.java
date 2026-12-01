package condominio.services;

import condominio.entities.Condominio;
import condominio.repositories.CondominioRepository;
import org.springframework.stereotype.Service;

@Service
public class CondominioService extends CrudService<Condominio> {

    public CondominioService(CondominioRepository repo) {
        super(repo, "Condominio");
    }
}
