package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import condominio.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import condominio.entities.Entidad;
import condominio.dto.RegistroResponse;
import java.util.function.Function;
import condominio.services.CrudService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Endpoints REST comunes a todos los módulos (cada controlador hereda de esta clase):
 * <pre>
 * GET    /api/{recurso}        200            GET /api/{recurso}/{id}   200 | 404
 * POST   /api/{recurso}        201 | 400 | 409
 * PUT    /api/{recurso}/{id}   200 | 400 | 404 | 409
 * DELETE /api/{recurso}/{id}   204 | 404 | 409
 * </pre>
 */
public abstract class CrudController<T extends Entidad, I, O extends RegistroResponse> {

    protected final CrudService<T> service;

    protected final Function<I, T> modelo;
    protected final Function<T, O> respuesta;

    protected CrudController(CrudService<T> service, Function<I, T> modelo, Function<T, O> respuesta) {
        this.service = service;
        this.modelo = modelo;
        this.respuesta = respuesta;
    }

    @Operation(summary = "Listar registros")
    @ApiResponse(responseCode = "200", description = "Lista de registros", useReturnTypeSchema = true)
    @GetMapping
    public ResponseEntity<List<O>> listar() {
        return ResponseEntity.ok(service.listar().stream().map(respuesta).toList());
    }

    @Operation(summary = "Consultar un registro por su identificador")
    @ApiResponse(responseCode = "200", description = "Registro encontrado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id}")
    public ResponseEntity<O> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(respuesta.apply(service.buscarPorId(id)));
    }

    @Operation(summary = "Crear un registro")
    @ApiResponse(responseCode = "201", description = "Registro creado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    public ResponseEntity<O> crear(@Valid @RequestBody I datos) {
        T body = modelo.apply(datos);
        body.setId(null);
        T creado = service.guardar(body);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.getId()).toUri();
        return ResponseEntity.created(ubicacion).body(respuesta.apply(creado));
    }

    @Operation(summary = "Actualizar un registro")
    @ApiResponse(responseCode = "200", description = "Registro actualizado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/{id}")
    public ResponseEntity<O> actualizar(@PathVariable Long id, @Valid @RequestBody I datos) {
        T body = modelo.apply(datos);
        body.setId(id);
        return ResponseEntity.ok(respuesta.apply(service.guardar(body)));
    }

    @Operation(summary = "Eliminar un registro")
    @ApiResponse(responseCode = "204", description = "Registro eliminado", content = @Content)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
