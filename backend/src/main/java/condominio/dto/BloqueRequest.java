package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;

public class BloqueRequest {
    @Schema(name = "condominio")
    @Valid @NotNull public ReferenciaRequest condominio;

    @Schema(name = "nombre")
    @NotBlank(message = "Nombre es obligatorio") @Size(max = 40, message = "Nombre: máximo 40 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Nombre: " + Reglas.MSG_TEXTO) public String nombre;

    @Schema(name = "tipo")
    @NotBlank(message = "Tipo es obligatorio") @Pattern(regexp = "^(TORRE|MANZANA|BLOQUE|SECTOR)$", message = "Tipo: TORRE, MANZANA, BLOQUE o SECTOR") public String tipo = "TORRE";

    @Schema(name = "nroPisos")
    @Min(value = 1, message = "N.º de pisos: mínimo 1") @Max(value = 99, message = "N.º de pisos: máximo 99") public Integer nroPisos;

    @Schema(name = "descripcion")
    @Size(max = 200, message = "Descripción: máximo 200 caracteres") public String descripcion;
}
