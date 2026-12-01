package condominio.controllers;

import condominio.dto.PagoAccionDto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Pago;
import condominio.services.PagoService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** CRUD de pagos + validación por la administración + comprobante (archivo). */
@Tag(name = "Pago")
@RestController
@RequestMapping("/api/pagos")
public class PagoController extends CrudController<Pago, PagoRequest, PagoResponse> {

    private final PagoService pagos;

    public PagoController(PagoService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
        this.pagos = service;
    }

    @Operation(summary = "Validar el comprobante de un pago")
    @ApiResponse(responseCode = "200", description = "Pago validado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{id}/validar")
    public ResponseEntity<PagoResponse> validar(@PathVariable Long id) {
        return ResponseEntity.ok(ModelosApi.respuesta(pagos.validar(id)));
    }

    /** Cuerpo: {"motivo": "..."} */
    @Operation(summary = "Rechazar un pago en revisión")
    @ApiResponse(responseCode = "200", description = "Pago rechazado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{id}/rechazar")
    public ResponseEntity<PagoResponse> rechazar(@PathVariable Long id, @Valid @RequestBody RechazoPago body) {
        return ResponseEntity.ok(ModelosApi.respuesta(pagos.rechazar(id, body.motivo())));
    }


    /** Sube el comprobante (multipart/form-data, campo "archivo"). */
    @Operation(summary = "Adjuntar el comprobante de pago")
    @ApiResponse(responseCode = "200", description = "Comprobante adjuntado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "Conflicto con el estado del recurso o con un registro existente",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(value = "/{id}/comprobante", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PagoResponse> subirComprobante(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.ok(ModelosApi.respuesta(pagos.subirComprobante(id, archivo)));
    }

    /** Descarga / muestra el comprobante. */
    @Operation(summary = "Descargar el comprobante de pago")
    @ApiResponse(responseCode = "200", description = "Comprobante encontrado", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Recurso no encontrado",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{id}/comprobante")
    public ResponseEntity<Resource> verComprobante(@PathVariable Long id) throws IOException {
        Path ruta = pagos.archivoComprobante(id);
        String tipo = Files.probeContentType(ruta);
        return ResponseEntity.ok()
                .contentType(tipo == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(tipo))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + ruta.getFileName() + "\"")
                .body(new FileSystemResource(ruta));
    }
}
