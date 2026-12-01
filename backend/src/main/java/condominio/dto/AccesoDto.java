package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import condominio.entities.Reglas;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AccesoDto {
    private AccesoDto() {}

    public interface DatosPersonales {}

    public record Alta(
            @Schema(name = "id") long id,
            @Schema(name = "rol") String rol,
            @Schema(name = "estado") String estado
    ) {}

    public record Rol(
            @Schema(name = "id") long id,
            @Schema(name = "codigo") String codigo,
            @Schema(name = "nombre") String nombre,
            @Schema(name = "descripcion") String descripcion
    ) {}

    public record Usuario(
            @Schema(name = "id") long id,
            @Schema(name = "nombre") String nombre,
            @Schema(name = "correo") String correo,
            @Schema(name = "rol") String rol,
            @Schema(name = "tipoDocumento") String tipoDocumento,
            @Schema(name = "nroDocumento") String nroDocumento,
            @Schema(name = "telefono") String telefono,
            @Schema(name = "estado") String estado,
            @Schema(name = "versionSesion") @com.fasterxml.jackson.annotation.JsonIgnore long versionSesion,
            @Schema(name = "ultimoAcceso") java.time.LocalDateTime ultimoAcceso
    ) {}

    public record Registro(
            @Schema(name = "nombre") @NotBlank(groups = DatosPersonales.class) @Size(max = 80, groups = DatosPersonales.class)
            @Pattern(regexp = Reglas.NOMBRE, groups = DatosPersonales.class) String nombre,
            @Schema(name = "apellidos") @NotBlank(groups = DatosPersonales.class) @Size(max = 80, groups = DatosPersonales.class)
            @Pattern(regexp = Reglas.NOMBRE, groups = DatosPersonales.class) String apellidos,
            @Schema(name = "tipoDocumento") @NotBlank(groups = DatosPersonales.class) @Size(max = 10, groups = DatosPersonales.class) String tipoDocumento,
            @Schema(name = "nroDocumento") @NotBlank(groups = DatosPersonales.class) @Size(max = 15, groups = DatosPersonales.class) String nroDocumento,
            @Schema(name = "telefono") @Pattern(regexp = Reglas.TELEFONO, message = Reglas.MSG_TELEFONO, groups = DatosPersonales.class) String telefono,
            @Schema(name = "correo") @NotBlank @Email @Size(max = 190) String correo,
            @Schema(name = "clave") @NotBlank @Size(min = 12, max = 128) String clave,
            @Schema(name = "codigo") @Size(max = 128) String codigo
    ) {
        public Registro {
            if (nombre != null) nombre = nombre.strip();
            if (apellidos != null) apellidos = apellidos.strip();
            if (telefono != null) telefono = telefono.isBlank() ? null : telefono.strip();
        }
    }
}
