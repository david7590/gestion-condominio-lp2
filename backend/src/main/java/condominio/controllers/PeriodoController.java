package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Periodo;
import condominio.services.PeriodoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** CRUD de periodos + acciones del ciclo: liquidar, revertir y cerrar. */
@Tag(name = "Periodo")
@RestController
@RequestMapping("/api/periodos")
public class PeriodoController extends CrudController<Periodo, PeriodoRequest, PeriodoResponse> {

    private final PeriodoService periodos;

    public PeriodoController(PeriodoService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
        this.periodos = service;
    }

    @Operation(summary = "Consultar · vista previa")
    @GetMapping("/{id}/vista-previa")
    public ResponseEntity<RepartoResponse> vistaPrevia(@PathVariable Long id) {
        return ResponseEntity.ok(ModelosApi.respuesta(periodos.vistaPrevia(id)));
    }

    /** Prorratea los gastos y genera los recibos de todas las unidades. */
    @Operation(summary = "Registrar o ejecutar · liquidar")
    @PostMapping("/{id}/liquidar")
    public ResponseEntity<PeriodoResponse> liquidar(@PathVariable Long id) {
        return ResponseEntity.ok(ModelosApi.respuesta(periodos.liquidar(id)));
    }

    /** Borra los recibos generados (solo si no hay pagos) y vuelve a ABIERTO. */
    @Operation(summary = "Registrar o ejecutar · revertir")
    @PostMapping("/{id}/revertir")
    public ResponseEntity<PeriodoResponse> revertir(@PathVariable Long id) {
        return ResponseEntity.ok(ModelosApi.respuesta(periodos.revertir(id)));
    }

    @Operation(summary = "Registrar o ejecutar · cerrar")
    @PostMapping("/{id}/cerrar")
    public ResponseEntity<PeriodoResponse> cerrar(@PathVariable Long id) {
        return ResponseEntity.ok(ModelosApi.respuesta(periodos.cerrar(id)));
    }
}
