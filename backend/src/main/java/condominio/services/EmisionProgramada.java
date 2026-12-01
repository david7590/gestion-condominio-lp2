package condominio.services;

import condominio.config.CambiosEnVivo;
import java.time.LocalDate;
import java.time.ZoneId;
import org.slf4j.LoggerFactory;
import condominio.repositories.EmisionRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class EmisionProgramada {
    private final EmisionRepository registros;
    private final PeriodoService periodos;
    private final CambiosEnVivo cambios;

    public EmisionProgramada(EmisionRepository registros, PeriodoService periodos, CambiosEnVivo cambios) {
        this.registros = registros;
        this.periodos = periodos;
        this.cambios = cambios;
    }

    @Scheduled(cron = "0 0 6,12,18 * * *", zone = "America/Lima")
    void emitir() {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Lima"));
        for (Long id : registros.pendientes(hoy)) {
            try {
                periodos.liquidar(id);
                cambios.avisar();
            } catch (IllegalStateException ex) {
                LoggerFactory.getLogger(EmisionProgramada.class).warn("No se emitió el periodo {}: {}", id, ex.getMessage());
            }
        }
    }
}
