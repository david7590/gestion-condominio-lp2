package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

public record RepartoResponse(
        @Schema(description = "Total de los gastos a repartir") BigDecimal total,
        @Schema(description = "Distribución por departamento") List<CuotaRepartida> cuotas) {
    public record CuotaRepartida(
            @Schema(description = "Departamento al que se asigna el importe") UnidadResponse unidad,
            @Schema(description = "Porcentaje de reparto") BigDecimal porcentaje,
            @Schema(description = "Importe antes de recargos") BigDecimal subtotal,
            @Schema(description = "Desglose de conceptos") List<Concepto> conceptos) {}

    public record Concepto(
            @Schema(description = "Categoría del gasto") CategoriaGastoResponse categoria,
            @Schema(description = "Total de la categoría en el período") BigDecimal totalCategoria,
            @Schema(description = "Importe asignado al departamento") BigDecimal monto) {}
}
