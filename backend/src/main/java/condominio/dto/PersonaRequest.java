package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.*;

public class PersonaRequest {
    @Schema(name = "tipoDocumento")
    @NotBlank(message = "Tipo de documento es obligatorio") @Size(max = 10) public String tipoDocumento = "DNI";

    @Schema(name = "nroDocumento")
    @NotBlank(message = "N.º de documento es obligatorio") @Size(max = 15) public String nroDocumento;

    @Schema(name = "nombres")
    @NotBlank(message = "Nombres es obligatorio") @Size(max = 80, message = "Nombres: máximo 80 caracteres") @Pattern(regexp = Reglas.NOMBRE, message = "Nombres: " + Reglas.MSG_NOMBRE) public String nombres;

    @Schema(name = "apellidos")
    @NotBlank(message = "Apellidos es obligatorio") @Size(max = 80, message = "Apellidos: máximo 80 caracteres") @Pattern(regexp = Reglas.NOMBRE, message = "Apellidos: " + Reglas.MSG_NOMBRE) public String apellidos;

    @Schema(name = "telefono")
    @Pattern(regexp = Reglas.TELEFONO, message = Reglas.MSG_TELEFONO) public String telefono;

    @Schema(name = "correo")
    @Pattern(regexp = Reglas.CORREO, message = Reglas.MSG_CORREO) @Size(max = 190) public String correo;
}
