package condominio.services;

import condominio.dto.UnidadResponse;
import condominio.mappers.ModelosApi;
import condominio.repositories.ReciboRepository;
import condominio.repositories.UnidadRepository;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MorosidadService {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final List<String> CON_DEUDA = List.of("PENDIENTE", "VENCIDO", "PARCIAL");

    private final UnidadRepository unidades;
    private final ReciboRepository recibos;

    public MorosidadService(UnidadRepository unidades, ReciboRepository recibos) {
        this.unidades = unidades;
        this.recibos = recibos;
    }

    @org.springframework.context.event.EventListener(org.springframework.boot.context.event.ApplicationReadyEvent.class)
    @Scheduled(cron = "15 0 * * * *", zone = "America/Lima")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void actualizarTodas() {
        var periodo = YearMonth.now(LIMA);
        unidades.findAll().stream().map(u -> u.getId()).sorted().forEach(id -> actualizar(id, periodo));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void actualizar(Long id) {
        actualizar(id, YearMonth.now(LIMA));
    }

    private void actualizar(Long id, YearMonth periodo) {
        var unidad = unidades.findLockedById(id).orElseThrow();
        boolean mora = recibos.existsByUnidadIdAndEstadoInAndPeriodoAnioLessThan(id, CON_DEUDA, periodo.getYear())
                || recibos.existsByUnidadIdAndEstadoInAndPeriodoAnioAndPeriodoMesLessThan(
                        id, CON_DEUDA, periodo.getYear(), periodo.getMonthValue());
        unidad.setMora(mora);
    }

    @Transactional(readOnly = true)
    public List<UnidadResponse> reporte() {
        return unidades.findByMoraTrueOrderByBloqueNombreAscNumeroAsc().stream().map(ModelosApi::respuesta).toList();
    }
}
