package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.*;

public record IncidenciaResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "condominio") CondominioResponse condominio,
        @Schema(name = "unidad") UnidadResponse unidad,
        @Schema(name = "gasto") GastoResponse gasto,
        @Schema(name = "titulo") String titulo,
        @Schema(name = "ubicacion") String ubicacion,
        @Schema(name = "descripcion") String descripcion,
        @Schema(name = "encargado") String encargado,
        @Schema(name = "prioridad") String prioridad,
        @Schema(name = "estado") Byte estado,
        @Schema(name = "registrada") LocalDateTime registrada,
        @Schema(name = "cerrada") LocalDateTime cerrada) implements RegistroResponse {}
