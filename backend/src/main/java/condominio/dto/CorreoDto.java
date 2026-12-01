package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class CorreoDto {
    private CorreoDto() {}

    public record Pendiente(
            @Schema(name = "id") long id,
            @Schema(name = "idCondominio") long idCondominio,
            @Schema(name = "condominio") String condominio,
            @Schema(name = "idBloque") long idBloque,
            @Schema(name = "bloque") String bloque,
            @Schema(name = "unidad") String unidad,
            @Schema(name = "responsable") String responsable,
            @Schema(name = "correo") String correo,
            @Schema(name = "nroRecibo") String nroRecibo,
            @Schema(name = "vencimiento") LocalDate vencimiento,
            @Schema(name = "saldo") BigDecimal saldo,
            @Schema(name = "estado") String estado,
            @Schema(name = "idUnidad") long idUnidad,
            @Schema(name = "telefono") String telefono
    ) {}

    public record Solicitud(
            @Schema(name = "recibos") @NotEmpty @Size(max = 20) List<@NotNull @Positive Long> recibos
    ) {}

    public record Credenciales(
            @Schema(name = "remitente") @NotBlank @Email @Size(max = 190) String remitente,
            @Schema(name = "claveAplicacion") @NotBlank @Size(max = 40) String claveAplicacion,
            @Schema(name = "host") @Pattern(regexp = "(?i)smtp[.]gmail[.]com") String host,
            @Schema(name = "puerto") Integer puerto
    ) {}

    public record Resultado(
            @Schema(name = "id") long id,
            @Schema(name = "enviado") boolean enviado,
            @Schema(name = "mensaje") String mensaje
    ) {}
}
