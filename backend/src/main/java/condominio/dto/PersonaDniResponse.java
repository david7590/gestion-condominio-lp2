package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record PersonaDniResponse(
        @Schema(description = "Número de DNI", example = "12345678") String dni,
        @Schema(description = "Nombres de la persona") String nombres,
        @Schema(description = "Apellidos de la persona") String apellidos) {}
