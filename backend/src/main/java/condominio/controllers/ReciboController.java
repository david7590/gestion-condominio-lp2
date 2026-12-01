package condominio.controllers;

import condominio.services.SesionService;

import condominio.dto.AccesoDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.services.ReciboService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Recibos: solo lectura (los genera la liquidación del periodo). */
@Tag(name = "Recibo")
@RestController
@RequestMapping("/api/recibos")
public class ReciboController {

    private final ReciboService service;

    public ReciboController(ReciboService service) {
        this.service = service;
    }

    @Operation(summary = "Consultar · listar")
    @GetMapping
    public ResponseEntity<List<ReciboResponse>> listar(
            @RequestAttribute(SesionService.ACTOR) condominio.dto.AccesoDto.Usuario usuario) {
        return ResponseEntity.ok(service.listarParaRol(usuario.rol()).stream().map(ModelosApi::respuesta).toList());
    }

    @Operation(summary = "Consultar · obtener")
    @GetMapping("/{id}")
    public ResponseEntity<ReciboResponse> obtener(@PathVariable Long id) {
        return ResponseEntity.ok(ModelosApi.respuesta(service.buscarPorId(id)));
    }

    /** Líneas del recibo: cuánto le toca a la unidad de cada categoría de gasto. */
    @Operation(summary = "Consultar · detalle")
    @GetMapping("/{id}/detalle")
    public ResponseEntity<List<ReciboDetalleResponse>> detalle(@PathVariable Long id) {
        return ResponseEntity.ok(service.detalle(id).stream().map(ModelosApi::respuesta).toList());
    }

    /** Recalcula la mora de todos los recibos con deuda. */
    @Operation(summary = "Registrar o ejecutar · actualizar moras")
    @PostMapping("/actualizar-moras")
    public ResponseEntity<MorasActualizadasResponse> actualizarMoras() {
        return ResponseEntity.ok(new MorasActualizadasResponse(service.actualizarMoras()));
    }
}
