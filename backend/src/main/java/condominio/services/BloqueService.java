package condominio.services;

import condominio.entities.Bloque;
import condominio.repositories.BloqueRepository;
import condominio.repositories.CondominioRepository;
import condominio.repositories.UnidadRepository;
import org.springframework.stereotype.Service;

@Service
public class BloqueService extends CrudService<Bloque> {

    private final CondominioRepository condominioRepo;
    private final UnidadRepository unidadRepo;

    public BloqueService(BloqueRepository repo, CondominioRepository condominioRepo, UnidadRepository unidadRepo) {
        super(repo, "Bloque");
        this.condominioRepo = condominioRepo;
        this.unidadRepo = unidadRepo;
    }

    /** Regla: no se pueden quitar pisos que ya tienen unidades registradas. */
    @Override
    protected void preparar(Bloque e, Bloque anterior) {
        e.setCondominio(referencia(condominioRepo, e.getCondominio(), "condominio", true));
        if (e.getId() != null && e.getNroPisos() != null) {
            Integer pisoMaximo = unidadRepo.pisoMaximo(e.getId());
            if (pisoMaximo != null && pisoMaximo > e.getNroPisos()) {
                throw new IllegalStateException(e.getNombre() + " ya tiene unidades en el piso " + pisoMaximo
                        + ": no puede tener menos de " + pisoMaximo + " pisos");
            }
        }
    }
}
