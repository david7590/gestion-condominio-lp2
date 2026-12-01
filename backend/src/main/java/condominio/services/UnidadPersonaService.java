package condominio.services;

import condominio.entities.Departamento;
import condominio.entities.UnidadPersona;
import condominio.exception.ConflictoNegocioException;
import condominio.exception.RecursoNoEncontradoException;
import condominio.repositories.PersonaRepository;
import condominio.repositories.UnidadPersonaRepository;
import condominio.repositories.UnidadRepository;
import java.util.stream.Stream;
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

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void eliminar(Long id) {
        super.eliminar(id);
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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public UnidadPersona transferirResponsabilidad(Long id) {
        Long unidad = vinculoRepo.buscarIdUnidad(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El vínculo no existe"));
        ocupacion.bloquearUnidad(unidad);
        var destino = buscarPorId(id);
        if (!unidad.equals(destino.getUnidad().getId()) || !destino.getActivo()) {
            throw new ConflictoNegocioException("Selecciona un vínculo vigente de la unidad para transferir la responsabilidad");
        }
        if (Boolean.TRUE.equals(destino.getResponsablePago())) return destino;

        vinculoRepo.findByUnidadIdAndFechaFinIsNull(unidad).stream()
                .filter(v -> Boolean.TRUE.equals(v.getResponsablePago()))
                .findFirst()
                .ifPresent(anterior -> {
                    anterior.setResponsablePago(false);
                    vinculoRepo.saveAndFlush(anterior);
                });
        destino.setResponsablePago(true);
        return vinculoRepo.saveAndFlush(destino);
    }

    /**
     * Reglas:
     * <ul>
     *   <li>Con fecha de fin el vínculo es historial; sin fecha de fin está vigente.</li>
     *   <li>Una unidad con vínculos vigentes debe tener exactamente un responsable de pago.</li>
     *   <li>La misma persona no puede tener dos veces el mismo rol vigente en la unidad.</li>
     * </ul>
     */
    @Override
    protected void preparar(UnidadPersona e, UnidadPersona anterior) {
        if (e.getUnidad() == null || e.getUnidad().getId() == null) {
            throw new IllegalArgumentException("Debe seleccionar: unidad");
        }
        Long unidad = e.getUnidad().getId();
        Long unidadAnterior = anterior == null ? unidad : anterior.getUnidad().getId();
        Stream.of(unidad, unidadAnterior).distinct().sorted().forEach(ocupacion::bloquearUnidad);
        if (anterior != null) verificarUnidadDelVinculo(anterior);
        e.setUnidad(referencia(unidadRepo, e.getUnidad(), "unidad", true));
        e.setPersona(referencia(personaRepo, e.getPersona(), "persona", true));

        if (e.getFechaFin() != null && e.getFechaFin().isBefore(e.getFechaInicio())) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio");
        }
        if (!e.getActivo()) {
            e.setResponsablePago(false);
        }

        if (!unidad.equals(unidadAnterior)) {
            exigirResponsableSiQuedanVinculos(anterior.getUnidad(), e.getId(), false);
        }
        if (Boolean.TRUE.equals(e.getResponsablePago())) {
            if (tieneOtroResponsable(unidad, e.getId())) {
                throw new ConflictoNegocioException(nombreDepartamento(e.getUnidad())
                        + " ya cuenta con un responsable de pago registrado");
            }
        } else if (e.getActivo() || unidad.equals(unidadAnterior) && anterior != null) {
            exigirResponsableSiQuedanVinculos(e.getUnidad(), e.getId(), e.getActivo());
        }

        if (e.getActivo() && vinculoRepo.existeVigente(unidad, e.getPersona().getId(), e.getRol(), e.getId())) {
            throw new ConflictoNegocioException("Esta persona ya figura como " + e.getRol().toLowerCase() + " vigente de la unidad");
        }
    }

    @Override
    protected void antesDeEliminar(UnidadPersona vinculo) {
        ocupacion.bloquearUnidad(vinculo.getUnidad().getId());
        verificarUnidadDelVinculo(vinculo);
        exigirResponsableSiQuedanVinculos(vinculo.getUnidad(), vinculo.getId(), false);
    }

    private void exigirResponsableSiQuedanVinculos(Departamento unidad, Long excluido, boolean agregaVigente) {
        if (tieneOtroResponsable(unidad.getId(), excluido)) return;
        if (agregaVigente || vinculoRepo.findByUnidadIdAndFechaFinIsNull(unidad.getId()).stream()
                .anyMatch(v -> !v.getId().equals(excluido))) {
            throw new ConflictoNegocioException(nombreDepartamento(unidad)
                    + " debe tener un responsable de pago. Marca Sí al registrar el primer vínculo o transfiere la responsabilidad antes de quitarla.");
        }
    }

    private void verificarUnidadDelVinculo(UnidadPersona vinculo) {
        if (!vinculoRepo.buscarIdUnidad(vinculo.getId()).orElseThrow(
                () -> new RecursoNoEncontradoException("El vínculo no existe")).equals(vinculo.getUnidad().getId())) {
            throw new ConflictoNegocioException("El vínculo cambió de unidad. Actualiza la lista antes de continuar.");
        }
    }

    private static String nombreDepartamento(Departamento unidad) {
        return "El departamento " + unidad.getBloque().getNombre() + " - " + unidad.getNumero();
    }

    private boolean tieneOtroResponsable(Long unidad, Long vinculo) {
        return vinculo == null
                ? vinculoRepo.existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNull(unidad)
                : vinculoRepo.existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNullAndIdNot(unidad, vinculo);
    }
}
