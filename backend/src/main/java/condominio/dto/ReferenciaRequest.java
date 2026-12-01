package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReferenciaRequest(@Schema(description = "Identificador del registro") @NotNull @Positive Long id) {}
