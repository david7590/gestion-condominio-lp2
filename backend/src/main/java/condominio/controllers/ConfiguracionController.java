package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.services.ConfiguracionService;
import condominio.dto.ConfiguracionDto.*;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Configuracion")
@RestController
public class ConfiguracionController {
    private final ConfiguracionService servicio;

    public ConfiguracionController(ConfiguracionService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Consultar · cobranza")
    @GetMapping("/api/configuracion/cobranza/{id}")
    public ResponseEntity<Cobranza> cobranza(@PathVariable long id) {
        return ResponseEntity.ok(servicio.cobranza(id));
    }

    @Operation(summary = "Actualizar · guardar cobranza")
    @PutMapping("/api/configuracion/cobranza/{id}")
    public ResponseEntity<Cobranza> guardarCobranza(@PathVariable long id, @Valid @RequestBody Cobranza regla) {
        return ResponseEntity.ok(servicio.guardarCobranza(id, regla));
    }

    @Operation(summary = "Consultar · plantillas")
    @GetMapping("/api/configuracion/whatsapp")
    public ResponseEntity<Plantillas> plantillas() {
        return ResponseEntity.ok(servicio.plantillas());
    }

    @Operation(summary = "Actualizar · guardar plantillas")
    @PutMapping("/api/configuracion/whatsapp")
    public ResponseEntity<Plantillas> guardarPlantillas(@Valid @RequestBody Plantillas textos) {
        return ResponseEntity.ok(servicio.guardarPlantillas(textos));
    }

    @Operation(summary = "Consultar · contactos")
    @GetMapping("/api/contactos/whatsapp")
    public ResponseEntity<List<Contacto>> contactos(@RequestParam(required = false) Long condominio) {
        return ResponseEntity.ok(servicio.contactos(condominio));
    }

}
