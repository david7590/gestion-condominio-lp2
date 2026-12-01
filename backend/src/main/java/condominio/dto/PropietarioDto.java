package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class PropietarioDto {
    private PropietarioDto() {}

    public record ReciboPropio(
            @Schema(name = "id") Long id,
            @Schema(name = "nroRecibo") String nroRecibo,
            @Schema(name = "idUnidad") Long idUnidad,
            @Schema(name = "unidad") String unidad,
            @Schema(name = "idCondominio") Long idCondominio,
            @Schema(name = "fechaVencimiento") LocalDate fechaVencimiento,
            @Schema(name = "total") BigDecimal total,
            @Schema(name = "saldo") BigDecimal saldo,
            @Schema(name = "estado") String estado
    ) {}

    public record PagoPropio(
            @Schema(name = "id") Long id,
            @Schema(name = "recibo") String recibo,
            @Schema(name = "fechaPago") LocalDateTime fechaPago,
            @Schema(name = "monto") BigDecimal monto,
            @Schema(name = "metodoPago") String metodoPago,
            @Schema(name = "idCondominio") Long idCondominio,
            @Schema(name = "estado") String estado
    ) {}

    public record IncidenciaPropia(
            @Schema(name = "id") Long id,
            @Schema(name = "idCondominio") Long idCondominio,
            @Schema(name = "titulo") String titulo,
            @Schema(name = "ubicacion") String ubicacion,
            @Schema(name = "prioridad") String prioridad,
            @Schema(name = "estado") Byte estado,
            @Schema(name = "registrada") LocalDateTime registrada,
            @Schema(name = "cerrada") LocalDateTime cerrada
    ) {}

    public record RegistroCreado(
            @Schema(name = "id") Long id
    ) implements RegistroResponse {}
}
