package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public class PagoRequest {
    @Schema(name = "recibo")
    @Valid @NotNull public ReferenciaRequest recibo;

    @Schema(name = "persona")
    @Valid public ReferenciaRequest persona;

    @Schema(name = "fechaPago")
    @NotNull(message = "Fecha de pago es obligatoria") @PastOrPresent(message = "Fecha de pago: no puede ser futura") public LocalDateTime fechaPago = LocalDateTime.now().withSecond(0).withNano(0);

    @Schema(name = "monto")
    @NotNull(message = "Monto es obligatorio") @DecimalMin(value = "0.01", message = "Monto: debe ser al menos 0.01") @DecimalMax(value = "9999999", message = "Monto: máximo 9 999 999") @Digits(integer = 8, fraction = 2, message = "Monto: hasta 2 decimales") public BigDecimal monto;

    @Schema(name = "metodoPago")
    @NotBlank(message = "Método de pago es obligatorio") @Pattern(regexp = "^(EFECTIVO|TRANSFERENCIA|DEPOSITO|TARJETA|YAPE_PLIN)$",
            message = "Método de pago: EFECTIVO, TRANSFERENCIA, DEPOSITO, TARJETA o YAPE_PLIN") public String metodoPago;

    @Schema(name = "nroOperacion")
    @Size(max = 30, message = "N.º de operación: máximo 30 caracteres") @Pattern(regexp = Reglas.OPERACION, message = "N.º de operación: de 4 a 30 letras mayúsculas, números o guiones") public String nroOperacion;

    @Schema(name = "observacion")
    @Size(max = 200, message = "Observación: máximo 200 caracteres") public String observacion;
}
