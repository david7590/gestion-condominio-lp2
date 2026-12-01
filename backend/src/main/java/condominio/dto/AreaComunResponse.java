package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record AreaComunResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "condominio") CondominioResponse condominio,
        @Schema(name = "nombre") String nombre,
        @Schema(name = "capacidad") Integer capacidad,
        @Schema(name = "tarifa") BigDecimal tarifa,
        @Schema(name = "estado") String estado) implements RegistroResponse {}
