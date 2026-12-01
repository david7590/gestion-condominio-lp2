package condominio.controllers;

import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Residente;
import condominio.services.PersonaService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Módulo 2 · Personas. CRUD estándar heredado de {@link CrudController}. */
@Tag(name = "Persona")
@RestController
@RequestMapping("/api/personas")
public class PersonaController extends CrudController<Residente, PersonaRequest, PersonaResponse> {

    public PersonaController(PersonaService service) {
        super(service, ModelosApi::modelo, ModelosApi::respuesta);
    }
}
