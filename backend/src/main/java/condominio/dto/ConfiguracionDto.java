package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class ConfiguracionDto {
    private ConfiguracionDto() {}

    public record Plantillas(
            @Schema(description = "Aviso de limpieza") @NotBlank @Size(max = 2000) String LIMPIEZA,
            @Schema(description = "Aviso de morosidad") @NotBlank @Size(max = 2000) String MORA,
            @Schema(description = "Aviso de incidencia") @NotBlank @Size(max = 2000) String INCIDENCIAS,
            @Schema(description = "Aviso de pago") @NotBlank @Size(max = 2000) String PAGO) {}


    public record Cobranza(
            @Schema(name = "diaEmision") @NotNull @Min(1) @Max(28) Integer diaEmision,
            @Schema(name = "diasGracia") @NotNull @Min(0) @Max(90) Integer diasGracia,
            @Schema(name = "tasaMora") @NotNull @DecimalMin("0.00") @DecimalMax("10.00")
                           @Digits(integer = 2, fraction = 2) BigDecimal tasaMora,
            @Schema(name = "emisionAutomatica") @NotNull Boolean emisionAutomatica
    ) {}

    public record Contacto(
            @Schema(name = "id") long id,
            @Schema(name = "nombre") String nombre,
            @Schema(name = "telefono") String telefono,
            @Schema(name = "rol") String rol
    ) {}
}
