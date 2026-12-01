package condominio.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        @Schema(description = "Instante UTC del error") Instant timestamp,
        @Schema(description = "Código HTTP") int status,
        @Schema(description = "Motivo HTTP") String error,
        @Schema(description = "Descripción del problema") String message,
        @Schema(description = "Ruta de la petición") String path,
        @Schema(description = "Errores de validación por campo") Map<String, String> detalles) {

    @JsonProperty("mensaje")
    public String mensaje() {
        return message;
    }
}
