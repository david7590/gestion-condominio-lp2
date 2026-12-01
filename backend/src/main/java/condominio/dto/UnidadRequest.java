package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public class UnidadRequest {
    @Schema(name = "bloque")
    @Valid @NotNull public ReferenciaRequest bloque;

    @Schema(name = "numero")
    @NotBlank(message = "Número es obligatorio") @Size(max = 10, message = "Número: máximo 10 caracteres") @Pattern(regexp = Reglas.CODIGO, message = "Número: solo letras mayúsculas, números y guion (ej.: 101, E-12)") public String numero;

    @Schema(name = "piso")
    @Min(value = -5, message = "Piso: mínimo -5 (sótanos)") @Max(value = 99, message = "Piso: máximo 99") public Integer piso;

    @Schema(name = "tipo")
    @NotBlank(message = "Tipo es obligatorio") @Pattern(regexp = "^(DEPARTAMENTO|CASA|LOCAL|ESTACIONAMIENTO|DEPOSITO|HABITACION)$",
            message = "Selecciona un tipo de unidad válido") public String tipo;

    @Schema(name = "areaM2")
    @NotNull(message = "Área (m²) es obligatoria") @DecimalMin(value = "0.01", message = "Área: debe ser mayor que 0") @DecimalMax(value = "99999", message = "Área: máximo 99 999 m²") @Digits(integer = 6, fraction = 2, message = "Área: hasta 2 decimales") public BigDecimal areaM2;

    @Schema(name = "alicuota")
    @DecimalMin(value = "0.0001", message = "Alícuota: debe ser mayor que 0 (o déjela vacía para calcularla por m²)") @DecimalMax(value = "100", message = "Alícuota: máximo 100 %") @Digits(integer = 3, fraction = 4, message = "Alícuota: hasta 4 decimales") public BigDecimal alicuota;

    @Schema(name = "estado")
    @NotBlank(message = "Estado es obligatorio") @Pattern(regexp = "^(OCUPADA|DESOCUPADA|EN_REMODELACION)$", message = "Estado: OCUPADA, DESOCUPADA o EN_REMODELACION") public String estado = "DESOCUPADA";

    @Schema(name = "precio")
    @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) public BigDecimal precio;

    @Schema(name = "estadoLimpieza")
    @NotNull @Min(1) @Max(2) public Byte estadoLimpieza = 2;

    @Schema(name = "proyectada")
    public Boolean proyectada;

    @Schema(name = "capacidad")
    @Min(1) @Max(999) public Integer capacidad;

    @Schema(name = "descripcion")
    @Size(max = 500) public String descripcion;
}
