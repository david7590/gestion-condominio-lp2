package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.UnidadPersona;
import condominio.services.UnidadPersonaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 2 · Propietarios, inquilinos y familiares de cada unidad. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "UnidadPersona")
@RestController
@RequestMapping("/api/unidad-personas")
public class UnidadPersonaController extends CrudController<UnidadPersona, UnidadPersonaRequest, UnidadPersonaResponse> {
    private final UnidadPersonaService vinculos;

    public UnidadPersonaController(UnidadPersonaService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
        this.vinculos = service;
    }

    @Operation(summary = "Registrar o ejecutar · asignar")
    @ApiResponse(responseCode = "201", description = "Vínculo de ocupación creado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/asignar")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<UnidadPersonaResponse> asignar(@Valid @RequestBody UnidadPersonaRequest vinculo) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ModelosApi.respuesta(vinculos.asignarLibre(ModelosApi.modelo(vinculo))));
    }

    @Operation(summary = "Transferir el pago a un vínculo vigente de la misma unidad")
    @ApiResponse(responseCode = "200", description = "Responsable actualizado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Vínculo no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "El vínculo no está vigente o cambió de unidad",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/{id}/responsable-pago")
    public ResponseEntity<UnidadPersonaResponse> transferirResponsabilidad(@PathVariable Long id) {
        return ResponseEntity.ok(ModelosApi.respuesta(vinculos.transferirResponsabilidad(id)));
    }
}
