package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;

public class UnidadPersonaRequest {
    @Schema(name = "unidad")
    @Valid @NotNull public ReferenciaRequest unidad;

    @Schema(name = "persona")
    @Valid @NotNull public ReferenciaRequest persona;

    @Schema(name = "rol")
    @NotBlank(message = "Rol es obligatorio") @Pattern(regexp = "^(PROPIETARIO|INQUILINO|FAMILIAR)$", message = "Rol: PROPIETARIO, INQUILINO o FAMILIAR") public String rol;

    @Schema(name = "reside")
    @NotNull(message = "Indique si reside en la unidad") public Boolean reside = true;

    @Schema(name = "responsablePago", description = "Marca al único responsable de pago vigente de la unidad", example = "true")
    @NotNull(message = "Indique si es responsable de pago") public Boolean responsablePago = false;

    @Schema(name = "fechaInicio")
    @NotNull(message = "Fecha de inicio es obligatoria") @PastOrPresent(message = "Fecha de inicio: no puede ser futura") public LocalDate fechaInicio;

    @Schema(name = "fechaFin")
    public LocalDate fechaFin;

    @Schema(name = "observacion")
    @Size(max = 200, message = "Observación: máximo 200 caracteres") public String observacion;
}
