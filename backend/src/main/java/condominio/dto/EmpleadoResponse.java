package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record EmpleadoResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "condominio") CondominioResponse condominio,
        @Schema(name = "persona") PersonaResponse persona,
        @Schema(name = "cargo") String cargo,
        @Schema(name = "turno") String turno,
        @Schema(name = "fechaContratacion") LocalDate fechaContratacion,
        @Schema(name = "sueldo") BigDecimal sueldo,
        @Schema(name = "estado") String estado) implements RegistroResponse {}
