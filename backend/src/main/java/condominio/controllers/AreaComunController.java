package condominio.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.AreaComun;
import condominio.services.AreaComunService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 4 · Áreas comunes. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "AreaComun")
@RestController
@RequestMapping("/api/areas-comunes")
public class AreaComunController extends CrudController<AreaComun, AreaComunRequest, AreaComunResponse> {

    public AreaComunController(AreaComunService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
    }
}
