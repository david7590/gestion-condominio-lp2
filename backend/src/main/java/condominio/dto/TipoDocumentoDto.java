package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public final class TipoDocumentoDto {
    private TipoDocumentoDto() {}

    public record Tipo(
            @Schema(name = "codigo") String codigo,
            @Schema(name = "nombre") String nombre,
            @Schema(name = "indicacion") String indicacion,
            @Schema(name = "soloDigitos") boolean soloDigitos,
            @Schema(name = "patron") String patron
    ) {}
}
