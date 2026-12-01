package condominio.services;

import condominio.entities.Empleado;
import condominio.repositories.CondominioRepository;
import condominio.repositories.EmpleadoRepository;
import condominio.repositories.PersonaRepository;
import org.springframework.stereotype.Service;

@Service
public class EmpleadoService extends CrudService<Empleado> {

    private final CondominioRepository condominioRepo;
    private final PersonaRepository personaRepo;

    public EmpleadoService(EmpleadoRepository repo, CondominioRepository condominioRepo,
                           PersonaRepository personaRepo) {
        super(repo, "Empleado");
        this.condominioRepo = condominioRepo;
        this.personaRepo = personaRepo;
    }

    @Override
    protected void preparar(Empleado e, Empleado anterior) {
        e.setCondominio(referencia(condominioRepo, e.getCondominio(), "condominio", true));
        e.setPersona(referencia(personaRepo, e.getPersona(), "persona", true));
    }
}
