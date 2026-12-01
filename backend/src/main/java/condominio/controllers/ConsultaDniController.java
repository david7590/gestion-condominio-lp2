package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import condominio.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "200", description = "Persona encontrada", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "DNI no encontrado en el proveedor",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "502", description = "El proveedor de DNI rechazó la consulta o devolvió una respuesta inválida",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "503", description = "El proveedor de DNI no está disponible o falta configurarlo",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{dni}")
    public ResponseEntity<PersonaDniResponse> consultar(@PathVariable String dni) {
        return ResponseEntity.ok(consulta.consultar(dni));
    }
}
