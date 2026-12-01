package condominio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.UnidadResponse;
import condominio.services.MorosidadService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Morosidad")
@RestController
@RequestMapping("/api/recibos/morosos")
public class MorosidadController {
    private final MorosidadService morosidad;

    public MorosidadController(MorosidadService morosidad) {
        this.morosidad = morosidad;
    }

    @Operation(summary = "Listar unidades con cuotas de meses anteriores pendientes")
    @GetMapping
    public ResponseEntity<List<UnidadResponse>> listar() {
        return ResponseEntity.ok(morosidad.reporte());
    }

    @Operation(summary = "Actualizar los indicadores de mora")
    @PostMapping("/recalcular")
    public ResponseEntity<List<UnidadResponse>> recalcular() {
        morosidad.actualizarTodas();
        return ResponseEntity.ok(morosidad.reporte());
    }
}
