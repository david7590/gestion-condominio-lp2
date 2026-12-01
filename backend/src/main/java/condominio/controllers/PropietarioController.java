package condominio.controllers;

import condominio.services.SesionService;

import condominio.dto.AccesoDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.services.PropietarioService;
import condominio.dto.*;
import jakarta.validation.Valid;
import java.util.List;
import condominio.dto.PropietarioDto.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Propietario")
@RestController
@RequestMapping("/api/propietario")
public class PropietarioController {
    private final PropietarioService servicio;

    public PropietarioController(PropietarioService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Consultar · recibos")
    @GetMapping("/recibos")
    public ResponseEntity<List<ReciboPropio>> recibos(@RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario) {
        return ResponseEntity.ok(servicio.recibos(usuario));
    }

    @Operation(summary = "Consultar · pagos")
    @GetMapping("/pagos")
    public ResponseEntity<List<PagoPropio>> pagos(@RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario) {
        return ResponseEntity.ok(servicio.pagos(usuario));
    }

    @Operation(summary = "Registrar o ejecutar · registrar pago")
    @ApiResponse(responseCode = "201", description = "Pago registrado para revisión", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/pagos")
    public ResponseEntity<RegistroCreado> registrarPago(@RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario,
            @Valid @RequestBody PagoRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrarPago(usuario, datos));
    }

    @Operation(summary = "Registrar o ejecutar · comprobante")
    @ApiResponse(responseCode = "204", description = "Comprobante adjuntado", content = @Content)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(value = "/pagos/{id}/comprobante", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> comprobante(@RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario,
            @PathVariable long id, @RequestParam("archivo") MultipartFile archivo) {
        servicio.comprobante(usuario, id, archivo);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Consultar · incidencias")
    @GetMapping("/incidencias")
    public ResponseEntity<List<IncidenciaPropia>> incidencias(@RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario) {
        return ResponseEntity.ok(servicio.incidencias(usuario));
    }

    @Operation(summary = "Registrar o ejecutar · registrar incidencia")
    @ApiResponse(responseCode = "201", description = "Incidencia registrada", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/incidencias")
    public ResponseEntity<RegistroCreado> registrarIncidencia(@RequestAttribute(SesionService.ACTOR) AccesoDto.Usuario usuario,
            @Valid @RequestBody IncidenciaRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.registrarIncidencia(usuario, datos));
    }

}
