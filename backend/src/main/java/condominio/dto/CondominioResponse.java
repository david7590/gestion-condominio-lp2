package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record CondominioResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "nombre") String nombre,
        @Schema(name = "ruc") String ruc,
        @Schema(name = "direccion") String direccion,
        @Schema(name = "distrito") String distrito,
        @Schema(name = "telefono") String telefono,
        @Schema(name = "correo") String correo,
        @Schema(name = "administrador") String administrador,
        @Schema(name = "telefonoAdmin") String telefonoAdmin,
        @Schema(name = "correoAdmin") String correoAdmin,
        @Schema(name = "banco") String banco,
        @Schema(name = "nroCuenta") String nroCuenta,
        @Schema(name = "diaVencimiento") Integer diaVencimiento,
        @Schema(name = "tasaMora") BigDecimal tasaMora,
        @Schema(name = "diasGracia") int diasGracia) implements RegistroResponse {}
