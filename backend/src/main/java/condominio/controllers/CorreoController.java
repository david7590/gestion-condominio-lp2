package condominio.controllers;

import condominio.dto.SmtpDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.services.CorreoService;
import condominio.dto.CorreoDto.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Correo")
@RestController
@RequestMapping("/api/correos")
public class CorreoController {
    private final CorreoService servicio;

    public CorreoController(CorreoService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Consultar · configuracion")
    @GetMapping("/configuracion")
    public ResponseEntity<SmtpDto.Estado> configuracion() {
        return ResponseEntity.ok(servicio.configuracion());
    }

    @Operation(summary = "Actualizar · configurar")
    @PutMapping("/configuracion")
    public ResponseEntity<SmtpDto.Estado> configurar(@Valid @RequestBody Credenciales datos) {
        return ResponseEntity.ok(servicio.configurar(datos));
    }

    @Operation(summary = "Consultar · pendientes")
    @GetMapping("/pendientes")
    public ResponseEntity<List<Pendiente>> pendientes() {
        return ResponseEntity.ok(servicio.pendientes());
    }

    @Operation(summary = "Registrar o ejecutar · enviar")
    @PostMapping("/recordatorio")
    public ResponseEntity<List<Resultado>> enviar(@Valid @RequestBody Solicitud solicitud) {
        return ResponseEntity.ok(servicio.enviar(solicitud));
    }

}
