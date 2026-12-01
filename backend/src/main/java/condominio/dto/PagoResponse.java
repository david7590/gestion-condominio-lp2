package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record PagoResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "recibo") ReciboResponse recibo,
        @Schema(name = "persona") PersonaResponse persona,
        @Schema(name = "fechaPago") LocalDateTime fechaPago,
        @Schema(name = "monto") BigDecimal monto,
        @Schema(name = "metodoPago") String metodoPago,
        @Schema(name = "nroOperacion") String nroOperacion,
        @Schema(name = "comprobante") String comprobante,
        @Schema(name = "estado") String estado,
        @Schema(name = "fechaValidacion") LocalDateTime fechaValidacion,
        @Schema(name = "observacion") String observacion) implements RegistroResponse {}
