package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record GastoResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "periodo") PeriodoResponse periodo,
        @Schema(name = "categoria") CategoriaGastoResponse categoria,
        @Schema(name = "proveedor") ProveedorResponse proveedor,
        @Schema(name = "descripcion") String descripcion,
        @Schema(name = "nroFactura") String nroFactura,
        @Schema(name = "fechaEmision") LocalDate fechaEmision,
        @Schema(name = "monto") BigDecimal monto) implements RegistroResponse {}
