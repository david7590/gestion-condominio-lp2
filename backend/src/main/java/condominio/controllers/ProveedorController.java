package condominio.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Proveedor;
import condominio.services.ProveedorService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 3 · Proveedores. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "Proveedor")
@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController extends CrudController<Proveedor, ProveedorRequest, ProveedorResponse> {

    public ProveedorController(ProveedorService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
    }
}
