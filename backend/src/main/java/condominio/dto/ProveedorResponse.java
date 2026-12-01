package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.*;

public record ProveedorResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "categoria") CategoriaGastoResponse categoria,
        @Schema(name = "razonSocial") String razonSocial,
        @Schema(name = "ruc") String ruc,
        @Schema(name = "contacto") String contacto,
        @Schema(name = "telefono") String telefono,
        @Schema(name = "correo") String correo) implements RegistroResponse {}
