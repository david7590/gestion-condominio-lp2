package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

public final class OcupacionDto {
    private OcupacionDto() {}

    public record ResumenUnidad(
            @Schema(name = "id") long id,
            @Schema(name = "numero") String numero,
            @Schema(name = "tipo") String tipo,
            @Schema(name = "idCondominio") long idCondominio,
            @Schema(name = "condominio") String condominio,
            @Schema(name = "bloque") String bloque,
            @Schema(name = "precio") BigDecimal precio,
            @Schema(name = "capacidad") Integer capacidad,
            @Schema(name = "estadoLimpieza") int estadoLimpieza,
            @Schema(name = "disponibilidad") int disponibilidad
    ) {}

    public record PlanoUnidad(
            @Schema(name = "id") long id,
            @Schema(name = "numero") String numero,
            @Schema(name = "piso") Integer piso,
            @Schema(name = "idCondominio") long idCondominio,
            @Schema(name = "condominio") String condominio,
            @Schema(name = "idBloque") long idBloque,
            @Schema(name = "bloque") String bloque,
            @Schema(name = "nroPisos") Integer nroPisos,
            @Schema(name = "sotano") boolean sotano,
            @Schema(name = "precio") BigDecimal precio,
            @Schema(name = "estadoLimpieza") int estadoLimpieza,
            @Schema(name = "disponibilidad") int disponibilidad,
            @Schema(name = "ocupante") String ocupante,
            @Schema(name = "deuda") BigDecimal deuda,
            @Schema(name = "recibos") Integer recibos,
            @Schema(name = "vencida") boolean vencida,
            @Schema(name = "telefono") String telefono,
            @Schema(name = "incidenciasAbiertas") int incidenciasAbiertas,
            @Schema(name = "tipo") String tipo,
            @Schema(name = "proyectada") boolean proyectada,
            @Schema(name = "contacto") String contacto
    ) {}

    public record CuartoLimpieza(
            @Schema(name = "id") long id,
            @Schema(name = "numero") String numero,
            @Schema(name = "bloque") String bloque,
            @Schema(name = "estadoLimpieza") int estadoLimpieza,
            @Schema(name = "idCondominio") long idCondominio,
            @Schema(name = "condominio") String condominio
    ) {}
}
