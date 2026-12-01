package condominio.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Gasto;
import condominio.services.GastoService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 3 · Gastos (facturas) del mes. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "Gasto")
@RestController
@RequestMapping("/api/gastos")
public class GastoController extends CrudController<Gasto, GastoRequest, GastoResponse> {

    public GastoController(GastoService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
    }
}
