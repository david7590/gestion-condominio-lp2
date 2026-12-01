package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.*;

public record BloqueResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "condominio") CondominioResponse condominio,
        @Schema(name = "nombre") String nombre,
        @Schema(name = "tipo") String tipo,
        @Schema(name = "nroPisos") Integer nroPisos,
        @Schema(name = "descripcion") String descripcion) implements RegistroResponse {}
