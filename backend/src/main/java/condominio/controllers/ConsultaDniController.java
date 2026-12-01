package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.PersonaDniResponse;
import condominio.services.ConsultaDniService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "ConsultaDni")
@RestController
@RequestMapping("/api/personas/dni")
public class ConsultaDniController {
    private final ConsultaDniService consulta;

    public ConsultaDniController(ConsultaDniService consulta) {
        this.consulta = consulta;
    }

    @Operation(summary = "Consultar una persona por DNI en la API externa")
    @GetMapping("/{dni}")
    public ResponseEntity<PersonaDniResponse> consultar(@PathVariable String dni) {
        return ResponseEntity.ok(consulta.consultar(dni));
    }
}
