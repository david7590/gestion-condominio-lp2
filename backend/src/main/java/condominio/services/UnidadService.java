package condominio.services;

import condominio.entities.Departamento;
import condominio.repositories.BloqueRepository;
import condominio.repositories.UnidadRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Unidades del condominio.
 * <p>
 * Alícuota (% de participación en los gastos): se puede escribir a mano o dejar vacía.
 * Si se deja vacía, se recalculan las alícuotas de TODAS las unidades del condominio según su área
 * (m² de la unidad ÷ m² totales × 100), de modo que siempre sumen exactamente 100 %.
 * Se pueden agregar todas las unidades que se quiera; el 100 % solo se exige al liquidar un periodo.
 */
@Service
public class UnidadService extends CrudService<Departamento> {

    private final UnidadRepository unidadRepo;
    private final BloqueRepository bloqueRepo;

    public UnidadService(UnidadRepository repo, BloqueRepository bloqueRepo) {
        super(repo, "Unidad");
        this.unidadRepo = repo;
        this.bloqueRepo = bloqueRepo;
    }

    @Override
    @Transactional
    public Departamento guardar(Departamento e) {
        boolean calcularPorArea = e.getAlicuota() == null;
        if (calcularPorArea) {
            e.setAlicuota(BigDecimal.ONE);   // provisional: se reemplaza al recalcular por área
        }
        Departamento guardada = super.guardar(e);
        if (calcularPorArea) {
            recalcularPorArea(guardada.getBloque().getCondominio().getId());
            guardada = buscarPorId(guardada.getId());
        }
        return guardada;
    }

    /**
     * Reglas: número único dentro del bloque y piso dentro de los pisos de la torre
     * (0 y negativos = sótanos, siempre permitidos).
     */
    @Override
    protected void preparar(Departamento e, Departamento anterior) {
        if (anterior != null) e.setMora(anterior.isMora());
        if (e.getProyectada() == null) {
            e.setProyectada(anterior != null && Boolean.TRUE.equals(anterior.getProyectada()));
        }
        if (e.getPrecio() == null && (anterior == null || anterior.getPrecio() != null)) {
            throw new IllegalArgumentException("Ingrese un precio mayor que cero");
        }
        e.setBloque(referencia(bloqueRepo, e.getBloque(), "bloque", true));

        Integer pisos = e.getBloque().getNroPisos();
        if (e.getPiso() != null && pisos != null && e.getPiso() > pisos) {
            throw new IllegalStateException(e.getBloque().getNombre() + " tiene " + pisos + (pisos == 1 ? " piso" : " pisos")
                    + ": el piso de la unidad debe estar entre 1 y " + pisos
                    + " (use 0 o negativos para sótanos). Si la torre creció, cambie primero su número de pisos.");
        }

        boolean repetido = e.getId() == null
                ? unidadRepo.existsByBloqueIdAndNumero(e.getBloque().getId(), e.getNumero())
                : unidadRepo.existsByBloqueIdAndNumeroAndIdNot(e.getBloque().getId(), e.getNumero(), e.getId());
        if (repetido) {
            throw new IllegalStateException("Ya existe la unidad " + e.getNumero() + " en " + e.getBloque().getNombre());
        }
    }

    /**
     * Reparte el 100 % entre todas las unidades del condominio en proporción a su área.
     * Ej.: 3 unidades de 50, 50 y 100 m² → 25 %, 25 % y 50 %.
     */
    @Transactional
    public List<Departamento> recalcularPorArea(Long condominio) {
        List<Departamento> unidades = unidadRepo.deCondominio(condominio);
        if (unidades.isEmpty()) {
            throw new IllegalStateException("El condominio no tiene unidades");
        }
        List<BigDecimal> alicuotas = CalculoCobros.alicuotasPorArea(unidades.stream().map(Departamento::getAreaM2).toList());
        for (int i = 0; i < unidades.size(); i++) {
            unidades.get(i).setAlicuota(alicuotas.get(i));
        }
        return unidadRepo.saveAll(unidades);
    }
}
