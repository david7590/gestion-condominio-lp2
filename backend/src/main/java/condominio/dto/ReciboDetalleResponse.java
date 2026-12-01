package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record ReciboDetalleResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "categoria") CategoriaGastoResponse categoria,
        @Schema(name = "totalCategoria") BigDecimal totalCategoria,
        @Schema(name = "monto") BigDecimal monto) implements RegistroResponse {}
