package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;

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
    @GetMapping
    public ResponseEntity<List<O>> listar() {
        return ResponseEntity.ok(service.listar().stream().map(respuesta).toList());
    }

    @Operation(summary = "Consultar un registro por su identificador")
    @GetMapping("/{id}")
    public ResponseEntity<O> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(respuesta.apply(service.buscarPorId(id)));
    }

    @Operation(summary = "Crear un registro")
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
    @PutMapping("/{id}")
    public ResponseEntity<O> actualizar(@PathVariable Long id, @Valid @RequestBody I datos) {
        T body = modelo.apply(datos);
        body.setId(id);
        return ResponseEntity.ok(respuesta.apply(service.guardar(body)));
    }

    @Operation(summary = "Eliminar un registro")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
