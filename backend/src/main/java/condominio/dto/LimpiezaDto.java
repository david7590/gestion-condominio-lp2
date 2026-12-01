package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class LimpiezaDto {
    private LimpiezaDto() {}

    public record Limpieza(
            @Schema(name = "estadoLimpieza") @NotNull @Min(1) @Max(2) Integer estadoLimpieza
    ) {}

    public record LimpiezaLote(
            @Schema(name = "unidades") @NotEmpty @Size(max = 100) List<@NotNull @Positive Long> unidades,
            @Schema(name = "estadoLimpieza") @NotNull @Min(1) @Max(2) Integer estadoLimpieza
    ) {}
}
