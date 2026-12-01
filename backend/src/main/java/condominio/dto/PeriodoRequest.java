package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public class PeriodoRequest {
    @Schema(name = "condominio")
    @Valid @NotNull public ReferenciaRequest condominio;

    @Schema(name = "anio")
    @NotNull(message = "Año es obligatorio") @Min(value = 2000, message = "Año: desde 2000") @Max(value = 2100, message = "Año: hasta 2100") public Integer anio;

    @Schema(name = "mes")
    @NotNull(message = "Mes es obligatorio") @Min(value = 1, message = "Mes: de 1 a 12") @Max(value = 12, message = "Mes: de 1 a 12") public Integer mes;

    @Schema(name = "metodoReparto")
    @NotBlank(message = "Método de reparto es obligatorio") @Pattern(regexp = "^(ALICUOTA|PARTES_IGUALES)$", message = "Método de reparto: ALICUOTA o PARTES_IGUALES") public String metodoReparto = "ALICUOTA";

    @Schema(name = "fechaEmision")
    public LocalDate fechaEmision;

    @Schema(name = "fechaVencimiento")
    public LocalDate fechaVencimiento;

    @Schema(name = "totalGastos")
    public BigDecimal totalGastos = BigDecimal.ZERO;

    @Schema(name = "estado")
    public String estado = "ABIERTO";
}
