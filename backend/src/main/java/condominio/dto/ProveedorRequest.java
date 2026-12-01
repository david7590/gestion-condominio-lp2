package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;

public class ProveedorRequest {
    @Schema(name = "categoria")
    @Valid public ReferenciaRequest categoria;

    @Schema(name = "razonSocial")
    @NotBlank(message = "Razón social es obligatoria") @Size(max = 150, message = "Razón social: máximo 150 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Razón social: " + Reglas.MSG_TEXTO) public String razonSocial;

    @Schema(name = "ruc")
    @NotBlank(message = "RUC es obligatorio") @Pattern(regexp = Reglas.RUC, message = Reglas.MSG_RUC) public String ruc;

    @Schema(name = "contacto")
    @Size(max = 100, message = "Contacto: máximo 100 caracteres") @Pattern(regexp = Reglas.NOMBRE, message = "Contacto: " + Reglas.MSG_NOMBRE) public String contacto;

    @Schema(name = "telefono")
    @Pattern(regexp = Reglas.TELEFONO, message = Reglas.MSG_TELEFONO) public String telefono;

    @Schema(name = "correo")
    @Pattern(regexp = Reglas.CORREO, message = Reglas.MSG_CORREO) @Size(max = 100) public String correo;
}
