package condominio.services;

import condominio.entities.AreaComun;
import condominio.repositories.AreaComunRepository;
import condominio.repositories.CondominioRepository;
import org.springframework.stereotype.Service;

@Service
public class AreaComunService extends CrudService<AreaComun> {

    private final CondominioRepository condominioRepo;

    public AreaComunService(AreaComunRepository repo, CondominioRepository condominioRepo) {
        super(repo, "Área común");
        this.condominioRepo = condominioRepo;
    }

    @Override
    protected void preparar(AreaComun e, AreaComun anterior) {
        e.setCondominio(referencia(condominioRepo, e.getCondominio(), "condominio", true));
    }
}
