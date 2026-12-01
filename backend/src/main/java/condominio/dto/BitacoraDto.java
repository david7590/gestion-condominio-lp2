package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public final class BitacoraDto {
    private BitacoraDto() {}

    public record Evento(
            @Schema(description = "Identificador del evento") Long id,
            @Schema(description = "Fecha y hora local") LocalDateTime fecha,
            @Schema(description = "Cuenta que hizo el cambio") Long idUsuario,
            @Schema(description = "Nombre de la cuenta") String actor,
            @Schema(description = "Operación registrada") String accion,
            @Schema(description = "Método HTTP") String metodo,
            @Schema(description = "Ruta solicitada") String ruta,
            @Schema(description = "Módulo afectado") String entidad,
            @Schema(description = "Registro afectado") Long idRegistro,
            @Schema(description = "Código HTTP de la operación") Integer estadoHttp,
            @Schema(description = "Detalle auditado en JSON") String cambios) {}
}
