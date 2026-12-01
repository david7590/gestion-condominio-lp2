package condominio.config;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Configuration
@EnableScheduling
public class CambiosEnVivo {
    private final Set<SseEmitter> conexiones = ConcurrentHashMap.newKeySet();

    public SseEmitter conectar() {
        var conexion = new SseEmitter(0L);
        conexion.onCompletion(() -> conexiones.remove(conexion));
        conexion.onTimeout(() -> conexiones.remove(conexion));
        conexion.onError(error -> conexiones.remove(conexion));
        conexiones.add(conexion);
        enviar(conexion, SseEmitter.event().comment("conectado"));
        return conexion;
    }

    public void avisar() {
        conexiones.forEach(conexion -> enviar(conexion, SseEmitter.event().name("cambio").data("datos")));
    }

    @Scheduled(fixedRate = 25000)
    void mantenerConexion() {
        conexiones.forEach(conexion -> enviar(conexion, SseEmitter.event().comment("activo")));
    }

    // El estado de los vencimientos puede cambiar aunque nadie edite un registro.
    @Scheduled(cron = "0 0 0 * * *", zone = "America/Lima")
    void cambioDeDia() {
        avisar();
    }

    private void enviar(SseEmitter conexion, SseEmitter.SseEventBuilder evento) {
        try {
            conexion.send(evento);
        } catch (IOException | IllegalStateException desconectado) {
            conexiones.remove(conexion);
        }
    }
}
