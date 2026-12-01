package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Departamento;
import condominio.services.UnidadService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 1 · Estructura: unidades (CRUD + recálculo de alícuotas por m²). */
@Tag(name = "Unidad")
@RestController
@RequestMapping("/api/unidades")
public class UnidadController extends CrudController<Departamento, UnidadRequest, UnidadResponse> {

    private final UnidadService unidades;

    public UnidadController(UnidadService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
        this.unidades = service;
    }

    /** Recalcula las alícuotas de todo el condominio según los m² (suman 100 %). */
    @Operation(summary = "Registrar o ejecutar · recalcular")
    @PostMapping("/recalcular-alicuotas")
    public ResponseEntity<List<UnidadResponse>> recalcular(@RequestParam Long condominio) {
        return ResponseEntity.ok(unidades.recalcularPorArea(condominio).stream().map(ModelosApi::respuesta).toList());
    }
}
