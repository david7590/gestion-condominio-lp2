package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.config.CambiosEnVivo;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Tag(name = "Cambios")
@RestController
public class CambiosController {
    private final CambiosEnVivo cambios;

    public CambiosController(CambiosEnVivo cambios) {
        this.cambios = cambios;
    }

    @Operation(summary = "Consultar · conectar")
    @GetMapping(value = "/api/cambios", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> conectar() {
        return ResponseEntity.ok(cambios.conectar());
    }
}
