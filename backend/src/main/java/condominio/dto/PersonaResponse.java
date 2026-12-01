package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.*;

public record PersonaResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "tipoDocumento") String tipoDocumento,
        @Schema(name = "nroDocumento") String nroDocumento,
        @Schema(name = "nombres") String nombres,
        @Schema(name = "apellidos") String apellidos,
        @Schema(name = "telefono") String telefono,
        @Schema(name = "correo") String correo,
        @Schema(name = "tieneCuenta") boolean tieneCuenta) implements RegistroResponse {}
