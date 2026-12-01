package condominio.controllers;

import condominio.services.SesionService;

import condominio.dto.LimpiezaDto.*;
import condominio.dto.OcupacionDto;

import condominio.dto.AccesoDto;

import io.swagger.v3.oas.annotations.Operation;
import condominio.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.services.OcupacionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Ocupacion")
@RestController
public class OcupacionController {
    private final OcupacionService ocupacion;

    public OcupacionController(OcupacionService ocupacion) {
        this.ocupacion = ocupacion;
    }

    @Operation(summary = "Consultar · unidades")
    @GetMapping({"/api/panel/unidades", "/api/reportes/unidades"})
    public ResponseEntity<List<OcupacionDto.ResumenUnidad>> unidades(
            @RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario) {
        return ResponseEntity.ok(ocupacion.listar(usuario));
    }

    @Operation(summary = "Consultar · plano")
    @GetMapping("/api/panel/plano")
    public ResponseEntity<List<OcupacionDto.PlanoUnidad>> plano(@RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario) {
        return ResponseEntity.ok(ocupacion.plano(usuario));
    }

    @Operation(summary = "Consultar · unidades visibles")
    @GetMapping("/api/unidades/visibles")
    public ResponseEntity<List<?>> unidadesVisibles(@RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario) {
        return ResponseEntity.ok(ocupacion.visibles(usuario));
    }

    @Operation(summary = "Actualizar · limpieza")
    @ApiResponse(responseCode = "204", description = "Estado de limpieza actualizado", content = @Content)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/unidades/{id}/limpieza")
    public ResponseEntity<Void> limpieza(@PathVariable long id, @Valid @RequestBody Limpieza datos) {
        ocupacion.limpiar(id, datos.estadoLimpieza());
        return ResponseEntity.noContent().build();
    }


    @Operation(summary = "Actualizar · limpieza lote")
    @ApiResponse(responseCode = "204", description = "Estados de limpieza actualizados", content = @Content)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/api/unidades/limpieza-lote")
    public ResponseEntity<Void> limpiezaLote(@Valid @RequestBody LimpiezaLote datos) {
        ocupacion.limpiarLote(datos.unidades(), datos.estadoLimpieza());
        return ResponseEntity.noContent().build();
    }

}
