package condominio.services;

import condominio.exception.RecursoNoEncontradoException;
import condominio.entities.Cuota;
import condominio.entities.ReciboDetalle;
import condominio.repositories.PagoRepository;
import condominio.repositories.ReciboDetalleRepository;
import condominio.repositories.ReciboRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recibos (cuotas mensuales por unidad). No se crean a mano: los genera {@link PeriodoService#liquidar}.
 * Aquí se recalculan saldo, mora y estado.
 */
@Service
public class ReciboService {

    private final ReciboRepository repo;
    private final ReciboDetalleRepository detalleRepo;
    private final PagoRepository pagoRepo;

    public ReciboService(ReciboRepository repo, ReciboDetalleRepository detalleRepo, PagoRepository pagoRepo) {
        this.repo = repo;
        this.detalleRepo = detalleRepo;
        this.pagoRepo = pagoRepo;
    }

    @Transactional
    public List<Cuota> listarParaRol(String rol) {
        return "CONSULTA".equals(rol) ? listarSinCambios() : listar();
    }

    /** Lista los recibos con la mora al día. */
    @Transactional
    public List<Cuota> listar() {
        actualizarMoras();
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public List<Cuota> listarSinCambios() {
        return repo.findAll();
    }

    public Cuota buscarPorId(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new RecursoNoEncontradoException("Recibo con id " + id + " no existe"));
    }

    public List<ReciboDetalle> detalle(Long id) {
        buscarPorId(id);
        return detalleRepo.findByReciboIdOrderByCategoriaNombre(id);
    }

    /** Recalcula todos los recibos con deuda (los vencidos van sumando mora). */
    @Transactional
    public int actualizarMoras() {
        LocalDate hoy = LocalDate.now();
        List<Cuota> conDeuda = repo.findByEstadoNotIn(List.of("PAGADO", "CANCELADA"));
        conDeuda.forEach(r -> recalcular(r, hoy));
        return conDeuda.size();
    }

    @Transactional
    public Cuota recalcular(Cuota r) {
        return recalcular(r, LocalDate.now());
    }

    /**
     * monto pagado = suma de pagos VALIDADOS.
     * mora = subtotal × tasa del condominio × meses de atraso (se congela cuando el recibo queda pagado).
     * total = subtotal + mora · saldo = total − pagado · estado según saldo y vencimiento.
     */
    @Transactional
    public Cuota recalcular(Cuota r, LocalDate hoy) {
        if ("CANCELADA".equals(r.getEstado())) return r;
        BigDecimal pagado = pagoRepo.suma(r.getId(), "VALIDADO", null);
        BigDecimal mora = r.getMora();
        boolean yaSaldado = pagado.compareTo(r.getSubtotal().add(mora)) >= 0;
        if (!yaSaldado) {
            mora = CalculoCobros.mora(r.getSubtotal(), r.getPeriodo().getCondominio().getTasaMora(),
                    r.getFechaVencimiento().plusDays(r.getPeriodo().getCondominio().getDiasGracia()), hoy);
        }
        BigDecimal total = r.getSubtotal().add(mora);
        BigDecimal saldo = total.subtract(pagado).max(BigDecimal.ZERO);
        r.setMora(mora);
        r.setTotal(total);
        r.setMontoPagado(pagado);
        r.setSaldo(saldo);
        r.setEstado(CalculoCobros.estadoRecibo(saldo, pagado, r.getFechaVencimiento(), hoy));
        return repo.save(r);
    }
}
