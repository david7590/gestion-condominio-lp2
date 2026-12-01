package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public class EmpleadoRequest {
    @Schema(name = "condominio")
    @Valid @NotNull public ReferenciaRequest condominio;

    @Schema(name = "persona")
    @Valid @NotNull public ReferenciaRequest persona;

    @Schema(name = "cargo")
    @NotBlank(message = "Cargo es obligatorio") @Size(max = 50, message = "Cargo: máximo 50 caracteres") @Pattern(regexp = Reglas.NOMBRE, message = "Cargo: " + Reglas.MSG_NOMBRE) public String cargo;

    @Schema(name = "turno")
    @NotBlank(message = "Turno es obligatorio") @Pattern(regexp = "^(MANANA|TARDE|NOCHE|ROTATIVO)$", message = "Turno: MANANA, TARDE, NOCHE o ROTATIVO") public String turno = "MANANA";

    @Schema(name = "fechaContratacion")
    @NotNull(message = "Fecha de contratación es obligatoria") @PastOrPresent(message = "Fecha de contratación: no puede ser futura") public LocalDate fechaContratacion;

    @Schema(name = "sueldo")
    @NotNull(message = "Sueldo es obligatorio") @DecimalMin(value = "0.00", message = "Sueldo: no puede ser negativo") @DecimalMax(value = "999999", message = "Sueldo: máximo 999 999") @Digits(integer = 8, fraction = 2) public BigDecimal sueldo;

    @Schema(name = "estado")
    @NotBlank(message = "Estado es obligatorio") @Pattern(regexp = "^(ACTIVO|INACTIVO)$", message = "Estado: ACTIVO o INACTIVO") public String estado = "ACTIVO";
}
