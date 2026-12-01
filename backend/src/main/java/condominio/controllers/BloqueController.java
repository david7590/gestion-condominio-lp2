package condominio.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Bloque;
import condominio.services.BloqueService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 1 · Estructura: torres, manzanas y bloques. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "Bloque")
@RestController
@RequestMapping("/api/bloques")
public class BloqueController extends CrudController<Bloque, BloqueRequest, BloqueResponse> {

    public BloqueController(BloqueService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
    }
}
