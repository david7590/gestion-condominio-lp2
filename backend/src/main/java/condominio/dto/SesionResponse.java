package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record SesionResponse(
        @Schema(description = "Módulos habilitados para el rol") List<Modulo> modulos,
        @Schema(description = "Identificador de cuenta, o cero si es anónima") long id,
        @Schema(description = "Nombre del rol") String nombreRol,
        @Schema(description = "Token requerido en peticiones de escritura") String csrf,
        @Schema(description = "Indica si la sesión tiene usuario") boolean autenticado,
        @Schema(description = "Nombre de la cuenta") String nombre,
        @Schema(description = "Código del rol") String rol,
        @Schema(description = "Permisos del rol") List<String> permisos) {

    public record Modulo(
            @Schema(description = "Código del módulo") int id,
            @Schema(description = "Página del módulo") String pagina,
            @Schema(description = "Nombre visible") String nombre,
            @Schema(description = "Permite modificar registros") boolean escritura) {}
}
