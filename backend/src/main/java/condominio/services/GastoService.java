package condominio.services;

import condominio.entities.Gasto;
import condominio.entities.Periodo;
import condominio.repositories.CategoriaGastoRepository;
import condominio.repositories.GastoRepository;
import condominio.repositories.PeriodoRepository;
import condominio.repositories.ProveedorRepository;
import org.springframework.stereotype.Service;

/** Paso 1 del ciclo mensual: registrar las facturas del mes en un periodo ABIERTO. */
@Service
public class GastoService extends CrudService<Gasto> {

    private final PeriodoRepository periodoRepo;
    private final CategoriaGastoRepository categoriaRepo;
    private final ProveedorRepository proveedorRepo;

    public GastoService(GastoRepository repo, PeriodoRepository periodoRepo,
                        CategoriaGastoRepository categoriaRepo, ProveedorRepository proveedorRepo) {
        super(repo, "Gasto");
        this.periodoRepo = periodoRepo;
        this.categoriaRepo = categoriaRepo;
        this.proveedorRepo = proveedorRepo;
    }

    @Override
    protected void preparar(Gasto e, Gasto anterior) {
        e.setPeriodo(referencia(periodoRepo, e.getPeriodo(), "periodo", true));
        e.setCategoria(referencia(categoriaRepo, e.getCategoria(), "categoría", true));
        e.setProveedor(referencia(proveedorRepo, e.getProveedor(), "proveedor", false));
        exigirAbierto(e.getPeriodo());
        if (anterior != null) {
            exigirAbierto(anterior.getPeriodo());
        }
    }

    @Override
    protected void antesDeEliminar(Gasto e) {
        exigirAbierto(e.getPeriodo());
    }

    private static void exigirAbierto(Periodo p) {
        if (!"ABIERTO".equals(p.getEstado())) {
            throw new IllegalStateException("El periodo " + p.getEtiqueta() + " está " + p.getEstado()
                    + ": sus gastos ya no se pueden modificar (revierta la liquidación primero)");
        }
    }
}
