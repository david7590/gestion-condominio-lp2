package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record EstadoCuentaResponse(
        @Schema(description = "Rol asignado") String rol,
        @Schema(description = "Estado de activación") String estado) {}
