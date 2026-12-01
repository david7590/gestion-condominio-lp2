package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.Instant;

public final class SesionDto {
    private SesionDto() {}

    public record SesionActiva(
            @Schema(name = "correo") String correo,
            @Schema(name = "rol") String rol,
            @Schema(name = "inicio") Instant inicio,
            @Schema(name = "actividad") Instant actividad,
            @Schema(name = "actual") boolean actual
    ) {}

    public record Perfil(
            @Schema(name = "correo") @NotBlank @Email @Size(max = 190) String correo,
            @Schema(name = "claveActual") @NotBlank @Size(max = 128) String claveActual,
            @Schema(name = "claveNueva") @Size(min = 12, max = 128) String claveNueva
    ) {}

    public record Estado(
            @Schema(name = "estado") @NotNull @Pattern(regexp = "ACTIVO|INACTIVO") String estado
    ) {}

    public record NuevaClave(
            @Schema(name = "clave") @NotBlank @Size(min = 12, max = 128) String clave
    ) {}

    public record CuentaEmpleado(
            @Schema(name = "empleado") @NotNull @Positive Long empleado,
            @Schema(name = "correo") @NotBlank @Email @Size(max = 190) String correo,
            @Schema(name = "clave") @NotBlank @Size(min = 12, max = 128) String clave,
            @Schema(name = "rol") @NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_]{1,19}") String rol,
            @Schema(name = "estado") @NotNull @Pattern(regexp = "ACTIVO|INACTIVO") String estado
    ) {}

    public record Login(
            @Schema(name = "correo") @NotBlank @Email @Size(max = 190) String correo,
            @Schema(name = "clave") @NotBlank @Size(max = 128) String clave
    ) {}

    public record Rol(
            @Schema(name = "rol") @NotNull @Pattern(regexp = "[A-Z][A-Z0-9_]{1,19}") String rol
    ) {}
}
