package condominio.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Condominio;
import condominio.services.CondominioService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 1 · Estructura: condominios. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "Condominio")
@RestController
@RequestMapping("/api/condominios")
public class CondominioController extends CrudController<Condominio, CondominioRequest, CondominioResponse> {

    public CondominioController(CondominioService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
    }
}
