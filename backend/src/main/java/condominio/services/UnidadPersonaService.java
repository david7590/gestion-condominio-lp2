package condominio.services;

import condominio.entities.UnidadPersona;
import condominio.repositories.PersonaRepository;
import condominio.repositories.UnidadPersonaRepository;
import condominio.repositories.UnidadRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UnidadPersonaService extends CrudService<UnidadPersona> {

    private final UnidadPersonaRepository vinculoRepo;
    private final UnidadRepository unidadRepo;
    private final PersonaRepository personaRepo;
    private final OcupacionService ocupacion;

    public UnidadPersonaService(UnidadPersonaRepository repo, UnidadRepository unidadRepo,
                                PersonaRepository personaRepo, OcupacionService ocupacion) {
        super(repo, "Vínculo unidad-persona");
        this.vinculoRepo = repo;
        this.unidadRepo = unidadRepo;
        this.personaRepo = personaRepo;
        this.ocupacion = ocupacion;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UnidadPersona guardar(UnidadPersona vinculo) {
        return super.guardar(vinculo);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UnidadPersona asignarLibre(UnidadPersona vinculo) {
        if (vinculo.getUnidad() == null || vinculo.getUnidad().getId() == null
                || !Boolean.TRUE.equals(vinculo.getReside()) || !vinculo.getActivo()) {
            throw new IllegalArgumentException("Selecciona una unidad y registra un residente vigente");
        }
        long id = vinculo.getUnidad().getId();
        ocupacion.bloquearUnidad(id);
        if (!ocupacion.libre(id)) throw new IllegalStateException("La unidad ya no está libre");
        vinculo.setId(null);
        return super.guardar(vinculo);
    }

    /**
     * Reglas:
     * <ul>
     *   <li>Con fecha de fin el vínculo es historial; sin fecha de fin está vigente.</li>
     *   <li>Solo un responsable de pago vigente por unidad, y debe ser propietario o inquilino.</li>
     *   <li>La misma persona no puede tener dos veces el mismo rol vigente en la unidad.</li>
     * </ul>
     */
    @Override
    protected void preparar(UnidadPersona e, UnidadPersona anterior) {
        if (e.getUnidad() != null && e.getUnidad().getId() != null) ocupacion.bloquearUnidad(e.getUnidad().getId());
        e.setUnidad(referencia(unidadRepo, e.getUnidad(), "unidad", true));
        e.setPersona(referencia(personaRepo, e.getPersona(), "persona", true));

        if (e.getFechaFin() != null && e.getFechaFin().isBefore(e.getFechaInicio())) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio");
        }
        if (!e.getActivo()) {
            e.setResponsablePago(false);
        }

        Long unidad = e.getUnidad().getId();
        if (Boolean.TRUE.equals(e.getResponsablePago())) {
            if ("FAMILIAR".equals(e.getRol())) {
                throw new IllegalStateException("El responsable de pago debe ser el propietario o el inquilino");
            }
            if (vinculoRepo.existeResponsable(unidad, e.getId())) {
                throw new IllegalStateException("La unidad ya tiene un responsable de pago vigente; quítele esa marca primero");
            }
        }

        if (e.getActivo() && vinculoRepo.existeVigente(unidad, e.getPersona().getId(), e.getRol(), e.getId())) {
            throw new IllegalStateException("Esta persona ya figura como " + e.getRol().toLowerCase() + " vigente de la unidad");
        }
    }
}
