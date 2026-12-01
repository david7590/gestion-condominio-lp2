package condominio.config;

import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfig {
    private static final Set<String> CONSULTAS_PUBLICAS =
            Set.of("/api/acceso/sesion", "/api/acceso/tipos-documento");
    private static final Set<String> ALTAS_PUBLICAS =
            Set.of("/api/acceso/login", "/api/acceso/registro");

    @Bean
    OpenApiCustomizer respuestasDeAcceso() {
        // Estas respuestas las produce el filtro antes de invocar el controlador.
        return api -> api.getPaths().forEach((ruta, recurso) ->
                recurso.readOperationsMap().forEach((metodo, operacion) -> {
                    if (CONSULTAS_PUBLICAS.contains(ruta) || ALTAS_PUBLICAS.contains(ruta)) {
                        return;
                    }
                    var respuestas = operacion.getResponses();
                    respuestas.putIfAbsent("401", error("Se requiere una sesión activa"));
                    respuestas.putIfAbsent("403", error("Permiso insuficiente o token CSRF inválido"));
                }));
    }

    private static ApiResponse error(String descripcion) {
        return new ApiResponse().description(descripcion).content(
                new Content().addMediaType("application/json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorResponse"))));
    }
}
