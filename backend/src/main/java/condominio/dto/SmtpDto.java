package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public final class SmtpDto {
    private SmtpDto() {}

    public record Estado(
            @Schema(name = "remitente") String remitente,
            @Schema(name = "host") String host,
            @Schema(name = "puerto") int puerto,
            @Schema(name = "configurada") boolean configurada,
            @Schema(name = "temporal") boolean temporal
    ) {}
}
