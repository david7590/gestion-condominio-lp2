package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record ReciboResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "periodo") PeriodoResponse periodo,
        @Schema(name = "unidad") UnidadResponse unidad,
        @Schema(name = "responsable") PersonaResponse responsable,
        @Schema(name = "nroRecibo") String nroRecibo,
        @Schema(name = "alicuotaAplicada") BigDecimal alicuotaAplicada,
        @Schema(name = "fechaEmision") LocalDate fechaEmision,
        @Schema(name = "fechaVencimiento") LocalDate fechaVencimiento,
        @Schema(name = "subtotal") BigDecimal subtotal,
        @Schema(name = "mora") BigDecimal mora,
        @Schema(name = "total") BigDecimal total,
        @Schema(name = "montoPagado") BigDecimal montoPagado,
        @Schema(name = "saldo") BigDecimal saldo,
        @Schema(name = "estado") String estado,
        @Schema(description = "Fecha de liquidación de la cuota") LocalDate fechaPago) implements RegistroResponse {}
