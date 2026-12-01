package condominio.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.CategoriaGasto;
import condominio.services.CategoriaGastoService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 3 · Categorías de gasto. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "CategoriaGasto")
@RestController
@RequestMapping("/api/categorias-gasto")
public class CategoriaGastoController extends CrudController<CategoriaGasto, CategoriaGastoRequest, CategoriaGastoResponse> {

    public CategoriaGastoController(CategoriaGastoService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
    }
}
