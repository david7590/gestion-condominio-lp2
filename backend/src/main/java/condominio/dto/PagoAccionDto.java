package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class PagoAccionDto {
    private PagoAccionDto() {}

    public record RechazoPago(@Schema(description = "Motivo del rechazo") @NotBlank @Size(max = 200) String motivo
    ) {}
}
