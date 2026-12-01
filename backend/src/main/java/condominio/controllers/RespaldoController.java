package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.services.RespaldoService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Respaldo")
@RestController
public class RespaldoController {
    private final RespaldoService servicio;

    public RespaldoController(RespaldoService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Registrar o ejecutar · respaldo")
    @PostMapping("/api/configuracion/respaldo")
    public ResponseEntity<InputStreamResource> respaldo() throws Exception {
        var respaldo = servicio.respaldo();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(respaldo.nombre()).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM).contentLength(respaldo.bytes())
                .body(new InputStreamResource(respaldo.entrada()));
    }
}
