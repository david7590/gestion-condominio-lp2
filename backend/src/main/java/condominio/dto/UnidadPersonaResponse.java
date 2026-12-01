package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.*;

public record UnidadPersonaResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "unidad") UnidadResponse unidad,
        @Schema(name = "persona") PersonaResponse persona,
        @Schema(name = "rol") String rol,
        @Schema(name = "reside") Boolean reside,
        @Schema(name = "responsablePago") Boolean responsablePago,
        @Schema(name = "fechaInicio") LocalDate fechaInicio,
        @Schema(name = "fechaFin") LocalDate fechaFin,
        @Schema(name = "observacion") String observacion,
        @Schema(name = "activo") boolean activo) implements RegistroResponse {}
