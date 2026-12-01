package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record PeriodoResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "condominio") CondominioResponse condominio,
        @Schema(name = "anio") Integer anio,
        @Schema(name = "mes") Integer mes,
        @Schema(name = "metodoReparto") String metodoReparto,
        @Schema(name = "fechaEmision") LocalDate fechaEmision,
        @Schema(name = "fechaVencimiento") LocalDate fechaVencimiento,
        @Schema(name = "totalGastos") BigDecimal totalGastos,
        @Schema(name = "estado") String estado,
        @Schema(description = "Mes y año en formato MM/AAAA") String etiqueta) implements RegistroResponse {}
