package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public class AreaComunRequest {
    @Schema(name = "condominio")
    @Valid @NotNull public ReferenciaRequest condominio;

    @Schema(name = "nombre")
    @NotBlank(message = "Nombre es obligatorio") @Size(max = 80, message = "Nombre: máximo 80 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Nombre: " + Reglas.MSG_TEXTO) public String nombre;

    @Schema(name = "capacidad")
    @NotNull(message = "Capacidad es obligatoria") @Min(value = 1, message = "Capacidad: mínimo 1") @Max(value = 10000, message = "Capacidad: máximo 10 000") public Integer capacidad;

    @Schema(name = "tarifa")
    @NotNull(message = "Tarifa es obligatoria") @DecimalMin(value = "0.00", message = "Tarifa: no puede ser negativa") @DecimalMax(value = "99999", message = "Tarifa: máximo 99 999") @Digits(integer = 8, fraction = 2) public BigDecimal tarifa = BigDecimal.ZERO;

    @Schema(name = "estado")
    @NotBlank(message = "Estado es obligatorio") @Pattern(regexp = "^(ACTIVA|INACTIVA|MANTENIMIENTO)$", message = "Estado: ACTIVA, INACTIVA o MANTENIMIENTO") public String estado = "ACTIVA";
}
