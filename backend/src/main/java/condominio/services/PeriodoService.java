package condominio.services;

import condominio.exception.RecursoNoEncontradoException;
import condominio.entities.*;
import condominio.repositories.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

/**
 * Periodo (mes) de cobro y su liquidación.
 * <pre>
 *  ABIERTO  --liquidar-->  LIQUIDADO  --cerrar-->  CERRADO
 *     ^                        |
 *     +-------revertir---------+   (solo si aún no hay pagos)
 * </pre>
 */
@Service
public class PeriodoService extends CrudService<Periodo> {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final CondominioRepository condominioRepo;
    private final GastoRepository gastoRepo;
    private final UnidadRepository unidadRepo;
    private final UnidadPersonaRepository vinculoRepo;
    private final ReciboRepository reciboRepo;
    private final ReciboDetalleRepository detalleRepo;
    private final PagoRepository pagoRepo;
    private final ReciboService reciboService;
    private final MorosidadService morosidad;

    public PeriodoService(PeriodoRepository repo, CondominioRepository condominioRepo, GastoRepository gastoRepo,
                          UnidadRepository unidadRepo, UnidadPersonaRepository vinculoRepo,
                          ReciboRepository reciboRepo, ReciboDetalleRepository detalleRepo,
                          PagoRepository pagoRepo, ReciboService reciboService, MorosidadService morosidad) {
        super(repo, "Periodo");
        this.condominioRepo = condominioRepo;
        this.gastoRepo = gastoRepo;
        this.unidadRepo = unidadRepo;
        this.vinculoRepo = vinculoRepo;
        this.reciboRepo = reciboRepo;
        this.detalleRepo = detalleRepo;
        this.pagoRepo = pagoRepo;
        this.reciboService = reciboService;
        this.morosidad = morosidad;
    }

    @Override
    protected void preparar(Periodo e, Periodo anterior) {
        e.setCondominio(referencia(condominioRepo, e.getCondominio(), "condominio", true));
        PeriodoRepository periodos = (PeriodoRepository) repo;
        boolean repetido = e.getId() == null
                ? periodos.existsByCondominioIdAndAnioAndMes(e.getCondominio().getId(), e.getAnio(), e.getMes())
                : periodos.existsByCondominioIdAndAnioAndMesAndIdNot(e.getCondominio().getId(), e.getAnio(), e.getMes(), e.getId());
        if (repetido) {
            throw new IllegalStateException("Ya existe el periodo " + e.getEtiqueta() + " para ese condominio");
        }
        if (anterior != null && !"ABIERTO".equals(anterior.getEstado())) {
            throw new IllegalStateException("Solo se puede editar un periodo ABIERTO (este está " + anterior.getEstado() + ")");
        }
        if (anterior != null && !anterior.getCondominio().getId().equals(e.getCondominio().getId())
                && gastoRepo.existsByPeriodoId(e.getId())) {
            throw new IllegalStateException("Un periodo con gastos registrados debe conservar su condominio");
        }
        // Estos campos los maneja el sistema, no el formulario
        e.setEstado("ABIERTO");
        e.setTotalGastos(BigDecimal.ZERO);
        e.setFechaEmision(null);
        if (e.getFechaVencimiento() == null) {
            // Por defecto vence el "día de vencimiento" del condominio en el mes siguiente
            e.setFechaVencimiento(YearMonth.of(e.getAnio(), e.getMes()).plusMonths(1)
                    .atDay(e.getCondominio().getDiaVencimiento()));
        }
    }

    @Override
    protected void antesDeEliminar(Periodo e) {
        if (!"ABIERTO".equals(e.getEstado())) {
            throw new IllegalStateException("Solo se puede eliminar un periodo ABIERTO; revierta la liquidación primero");
        }
        if (gastoRepo.existsByPeriodoId(e.getId())) {
            throw new IllegalStateException("El periodo tiene gastos registrados: elimínelos primero");
        }
    }

    /**
     * Paso 2 del ciclo: reparte los gastos del periodo entre todas las unidades del condominio
     * y genera un recibo por unidad con su detalle por categoría.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Periodo liquidar(Long id) {
        Periodo p = ((PeriodoRepository) repo).bloquear(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("El periodo no existe"));
        Reparto reparto = calcularReparto(p);
        LocalDate hoy = LocalDate.now(java.time.ZoneId.of("America/Lima"));
        List<Cuota> recibos = new ArrayList<>();
        for (CuotaReparto cuota : reparto.cuotas()) {
            Departamento u = cuota.unidad();
            Cuota r = new Cuota();
            r.setPeriodo(p);
            r.setUnidad(u);
            r.setResponsable(responsableDe(u));
            r.setNroRecibo(String.format("R%d%02d-%05d", p.getAnio(), p.getMes(), u.getId()));
            r.setAlicuotaAplicada(cuota.porcentaje());
            r.setFechaEmision(hoy);
            r.setFechaVencimiento(p.getFechaVencimiento());
            BigDecimal subtotal = cuota.subtotal();
            r.setSubtotal(subtotal);
            r.setTotal(subtotal);
            r.setSaldo(subtotal);
            r = reciboRepo.save(r);

            for (Concepto concepto : cuota.conceptos()) {
                ReciboDetalle d = new ReciboDetalle();
                d.setRecibo(r);
                d.setCategoria(concepto.categoria());
                d.setTotalCategoria(concepto.totalCategoria());
                d.setMonto(concepto.monto());
                detalleRepo.save(d);
            }
            recibos.add(r);
        }

        p.setTotalGastos(reparto.total());
        p.setFechaEmision(hoy);
        p.setEstado("LIQUIDADO");
        repo.save(p);
        reciboRepo.flush();
        recibos.forEach(r -> reciboService.recalcular(r, hoy));
        recibos.stream().map(r -> r.getUnidad().getId()).distinct().sorted().forEach(morosidad::actualizar);
        return p;
    }

    public record Concepto(CategoriaGasto categoria, BigDecimal totalCategoria, BigDecimal monto) {}
    public record CuotaReparto(Departamento unidad, BigDecimal porcentaje, BigDecimal subtotal, List<Concepto> conceptos) {}
    public record Reparto(BigDecimal total, List<CuotaReparto> cuotas) {}

    /** Simula la misma liquidación que se usa para emitir recibos. */
    @Transactional(readOnly = true)
    public Reparto vistaPrevia(Long id) {
        return calcularReparto(buscarPorId(id));
    }

    private Reparto calcularReparto(Periodo p) {
        if (!"ABIERTO".equals(p.getEstado())) {
            throw new IllegalStateException("El periodo " + p.getEtiqueta() + " ya está " + p.getEstado());
        }
        List<Gasto> gastos = gastoRepo.findByPeriodoId(p.getId());
        if (gastos.isEmpty()) {
            throw new IllegalStateException("El periodo " + p.getEtiqueta() + " no tiene gastos registrados");
        }
        List<Departamento> unidades = unidadRepo.deCondominio(p.getCondominio().getId());
        if (unidades.isEmpty()) {
            throw new IllegalStateException("El condominio no tiene unidades registradas");
        }

        boolean porAlicuota = "ALICUOTA".equals(p.getMetodoReparto());
        List<BigDecimal> pesos = new ArrayList<>();
        for (Departamento u : unidades) {
            pesos.add(porAlicuota ? u.getAlicuota() : BigDecimal.ONE);
        }
        if (porAlicuota) {
            BigDecimal suma = pesos.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            if (suma.compareTo(CIEN) != 0) {
                throw new IllegalStateException("Las alícuotas del condominio suman " + suma.stripTrailingZeros()
                        .toPlainString() + " %; deben sumar 100 % para repartir los gastos (o use PARTES_IGUALES)");
            }
        }

        // Total del periodo por categoría de gasto
        Map<Long, CategoriaGasto> categorias = new LinkedHashMap<>();
        Map<Long, BigDecimal> totales = new LinkedHashMap<>();
        for (Gasto g : gastos) {
            categorias.put(g.getCategoria().getId(), g.getCategoria());
            totales.merge(g.getCategoria().getId(), g.getMonto(), BigDecimal::add);
        }
        // Parte de cada unidad en cada categoría
        Map<Long, List<BigDecimal>> partes = new LinkedHashMap<>();
        totales.forEach((cat, total) -> partes.put(cat, CalculoCobros.repartir(total, pesos)));

        BigDecimal alicuotaIgual = CIEN.divide(BigDecimal.valueOf(unidades.size()), 4, RoundingMode.HALF_UP);
        List<CuotaReparto> cuotas = new ArrayList<>();
        for (int i = 0; i < unidades.size(); i++) {
            Departamento u = unidades.get(i);
            List<Concepto> conceptos = new ArrayList<>();
            BigDecimal subtotal = BigDecimal.ZERO;
            for (var entrada : partes.entrySet()) {
                Long categoria = entrada.getKey();
                BigDecimal monto = entrada.getValue().get(i);
                conceptos.add(new Concepto(categorias.get(categoria), totales.get(categoria), monto));
                subtotal = subtotal.add(monto);
            }
            cuotas.add(new CuotaReparto(u, porAlicuota ? u.getAlicuota() : alicuotaIgual, subtotal, conceptos));
        }
        return new Reparto(totales.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add), cuotas);
    }

    /** Deshace la liquidación (borra los recibos) para poder corregir gastos. Solo si nadie ha pagado. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Periodo revertir(Long id) {
        Periodo p = buscarPorId(id);
        if (!"LIQUIDADO".equals(p.getEstado())) {
            throw new IllegalStateException("Solo se puede revertir un periodo LIQUIDADO (este está " + p.getEstado() + ")");
        }
        var recibos = reciboRepo.findLockedByPeriodoId(id);
        if (pagoRepo.existsByReciboPeriodoId(id)) {
            throw new IllegalStateException("No se puede revertir: ya hay pagos registrados en recibos de este periodo");
        }
        detalleRepo.borrarDePeriodo(id);
        reciboRepo.deleteAll(recibos);
        reciboRepo.flush();
        recibos.stream().map(r -> r.getUnidad().getId()).distinct().sorted().forEach(morosidad::actualizar);
        p.setEstado("ABIERTO");
        p.setFechaEmision(null);
        p.setTotalGastos(BigDecimal.ZERO);
        return repo.save(p);
    }

    /** Cierra el periodo: ya no se puede revertir. */
    @Transactional
    public Periodo cerrar(Long id) {
        Periodo p = buscarPorId(id);
        if (!"LIQUIDADO".equals(p.getEstado())) {
            throw new IllegalStateException("Solo se puede cerrar un periodo LIQUIDADO (este está " + p.getEstado() + ")");
        }
        p.setEstado("CERRADO");
        return repo.save(p);
    }

    /** A nombre de quién sale el recibo: el responsable de pago vigente o, si no hay, un propietario vigente. */
    private Residente responsableDe(Departamento u) {
        List<UnidadPersona> vigentes = vinculoRepo.findByUnidadIdAndFechaFinIsNull(u.getId());
        return vigentes.stream().filter(v -> Boolean.TRUE.equals(v.getResponsablePago())).findFirst()
                .or(() -> vigentes.stream().filter(v -> "PROPIETARIO".equals(v.getRol())).findFirst())
                .map(UnidadPersona::getPersona)
                .orElse(null);
    }
}
