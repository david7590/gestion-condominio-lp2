package condominio.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Empleado;
import condominio.services.EmpleadoService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 4 · Empleados. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "Empleado")
@RestController
@RequestMapping("/api/empleados")
public class EmpleadoController extends CrudController<Empleado, EmpleadoRequest, EmpleadoResponse> {

    public EmpleadoController(EmpleadoService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
    }
}
