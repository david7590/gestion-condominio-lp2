package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.*;

public class CategoriaGastoRequest {
    @Schema(name = "nombre")
    @NotBlank(message = "Nombre es obligatorio") @Size(max = 60, message = "Nombre: máximo 60 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Nombre: " + Reglas.MSG_TEXTO) public String nombre;

    @Schema(name = "descripcion")
    @Size(max = 200, message = "Descripción: máximo 200 caracteres") public String descripcion;

    @Schema(name = "activa")
    @NotNull(message = "Indique si la categoría está activa") public Boolean activa = true;
}
