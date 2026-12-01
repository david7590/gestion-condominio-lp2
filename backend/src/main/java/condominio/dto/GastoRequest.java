package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public class GastoRequest {
    @Schema(name = "periodo")
    @Valid @NotNull public ReferenciaRequest periodo;

    @Schema(name = "categoria")
    @Valid @NotNull public ReferenciaRequest categoria;

    @Schema(name = "proveedor")
    @Valid public ReferenciaRequest proveedor;

    @Schema(name = "descripcion")
    @NotBlank(message = "Descripción es obligatoria") @Size(max = 150, message = "Descripción: máximo 150 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Descripción: " + Reglas.MSG_TEXTO) public String descripcion;

    @Schema(name = "nroFactura")
    @Size(max = 20, message = "N.º de factura: máximo 20 caracteres") @Pattern(regexp = Reglas.FACTURA, message = "N.º de factura: formato serie-número, ej.: F001-000123") public String nroFactura;

    @Schema(name = "fechaEmision")
    @NotNull(message = "Fecha de emisión es obligatoria") @PastOrPresent(message = "Fecha de emisión: no puede ser futura") public LocalDate fechaEmision;

    @Schema(name = "monto")
    @NotNull(message = "Monto es obligatorio") @DecimalMin(value = "0.01", message = "Monto: debe ser al menos 0.01") @DecimalMax(value = "9999999", message = "Monto: máximo 9 999 999") @Digits(integer = 8, fraction = 2, message = "Monto: hasta 2 decimales") public BigDecimal monto;
}
