package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.*;

public record UnidadResponse(
        @Schema(name = "id") Long id,
        @Schema(name = "bloque") BloqueResponse bloque,
        @Schema(name = "numero") String numero,
        @Schema(name = "piso") Integer piso,
        @Schema(name = "tipo") String tipo,
        @Schema(name = "areaM2") BigDecimal areaM2,
        @Schema(name = "alicuota") BigDecimal alicuota,
        @Schema(name = "estado") String estado,
        @Schema(name = "precio") BigDecimal precio,
        @Schema(name = "estadoLimpieza") Byte estadoLimpieza,
        @Schema(name = "proyectada") Boolean proyectada,
        @Schema(name = "capacidad") Integer capacidad,
        @Schema(name = "descripcion") String descripcion,
        @Schema(name = "disponibilidad") Integer disponibilidad,
        @Schema(description = "Indica si existen cuotas pendientes de meses anteriores") boolean mora) implements RegistroResponse {}
