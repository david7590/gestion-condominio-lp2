package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;

public class IncidenciaRequest {
    @Schema(name = "condominio")
    @Valid public ReferenciaRequest condominio;

    @Schema(name = "unidad")
    @Valid public ReferenciaRequest unidad;

    @Schema(name = "gasto")
    @Valid public ReferenciaRequest gasto;

    @Schema(name = "titulo") @NotBlank @Size(max = 100) public String titulo;
    @Schema(name = "ubicacion") @NotBlank @Size(max = 100) public String ubicacion;
    @Schema(name = "descripcion") @NotBlank @Size(max = 500) public String descripcion;
    @Schema(name = "encargado") @Size(max = 100) public String encargado;
    @Schema(name = "prioridad") @NotBlank @Pattern(regexp = "BAJA|MEDIA|ALTA") public String prioridad;
    @Schema(name = "estado") @NotNull @Min(1) @Max(3) public Byte estado = 1;

    @Schema(name = "registrada")
    public LocalDateTime registrada;

    @Schema(name = "cerrada")
    public LocalDateTime cerrada;
}
