package condominio.controllers;

import condominio.services.SesionService;

import condominio.dto.AccesoDto;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Incidencia;
import condominio.services.IncidenciaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Incidencia")
@RestController
@RequestMapping("/api/incidencias")
public class IncidenciaController extends CrudController<Incidencia, IncidenciaRequest, IncidenciaResponse> {
    private final HttpServletRequest solicitud;
    private final IncidenciaService incidencias;

    public IncidenciaController(IncidenciaService service, HttpServletRequest solicitud) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
        this.solicitud = solicitud;
        this.incidencias = service;
    }

    private boolean recepcion() {
        return solicitud.getAttribute(SesionService.ACTOR) instanceof AccesoDto.Usuario actor
                && "RECEPCION".equals(actor.rol());
    }


    @Override
    public ResponseEntity<List<IncidenciaResponse>> listar() {
        return ResponseEntity.ok(incidencias.listarVista(recepcion()));
    }

    @Override
    public ResponseEntity<IncidenciaResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(incidencias.obtenerVista(id, recepcion()));
    }

    @Override
    public ResponseEntity<IncidenciaResponse> crear(@Valid @RequestBody IncidenciaRequest datos) {
        var creado = incidencias.guardarVista(null, datos, recepcion());
        var ubicacion = org.springframework.web.servlet.support.ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creado.id()).toUri();
        return ResponseEntity.created(ubicacion).body(creado);
    }

    @Override
    public ResponseEntity<IncidenciaResponse> actualizar(@PathVariable Long id, @Valid @RequestBody IncidenciaRequest datos) {
        return ResponseEntity.ok(incidencias.guardarVista(id, datos, recepcion()));
    }
}
