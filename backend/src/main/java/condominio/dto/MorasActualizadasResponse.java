package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record MorasActualizadasResponse(
        @Schema(description = "Cantidad de recibos revisados") int recibosActualizados) {}
