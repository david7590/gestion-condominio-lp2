package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.*;

public record CategoriaGastoResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "nombre") String nombre,
        @Schema(name = "descripcion") String descripcion,
        @Schema(name = "activa") Boolean activa) implements RegistroResponse {}
