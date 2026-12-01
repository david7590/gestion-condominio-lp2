package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.services.BitacoraService;
import java.util.List;
import condominio.dto.BitacoraDto.Evento;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Bitacora")
@RestController
@RequestMapping("/api/bitacora")
public class BitacoraController {
    private final BitacoraService bitacora;
    public BitacoraController(BitacoraService bitacora) { this.bitacora = bitacora; }
    @Operation(summary = "Consultar · listar")
    @GetMapping
    public ResponseEntity<List<Evento>> listar() { return ResponseEntity.ok(bitacora.listar()); }

    // El interceptor registra la apertura del compositor. WhatsApp confirma el envío fuera del sistema.
    @Operation(summary = "Registrar o ejecutar · apertura whats app")
    @ApiResponse(responseCode = "204", description = "Apertura registrada", content = @Content)
    @PostMapping("/whatsapp-evento")
    public ResponseEntity<Void> aperturaWhatsApp() {
        return ResponseEntity.noContent().build();
    }
}
