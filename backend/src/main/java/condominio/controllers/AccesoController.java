package condominio.controllers;

import condominio.dto.TipoDocumentoDto;

import condominio.dto.SesionDto.*;
import condominio.dto.AccesoDto;
import condominio.dto.SesionResponse;
import condominio.dto.EstadoCuentaResponse;
import condominio.dto.LoginResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import condominio.services.AccesoService;
import condominio.services.SesionService;
import condominio.services.ModuloAcceso;
import condominio.services.TipoDocumentoService;
import java.util.Arrays;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "Acceso")
@RestController
@RequestMapping("/api/acceso")
public class AccesoController {
    private final AccesoService acceso;
    private final TipoDocumentoService tipos;
    private final SesionService sesiones;

    public AccesoController(AccesoService acceso, TipoDocumentoService tipos, SesionService sesiones) {
        this.acceso = acceso;
        this.tipos = tipos;
        this.sesiones = sesiones;
    }

    @Operation(summary = "Consultar · tipos documento")
    @GetMapping("/tipos-documento")
    public ResponseEntity<List<TipoDocumentoDto.Tipo>> tiposDocumento() {
        return ResponseEntity.ok(tipos.activos());
    }

    @Operation(summary = "Consultar la sesión y obtener el token CSRF")
    @GetMapping("/sesion")
    public ResponseEntity<SesionResponse> sesion(HttpServletRequest solicitud) {
        return ResponseEntity.ok(sesiones.sesion(solicitud));
    }

    @Operation(summary = "Registrar una cuenta")
    @PostMapping("/registro")
    public ResponseEntity<EstadoCuentaResponse> registrar(@Valid @RequestBody AccesoDto.Registro registro) {
        var alta = acceso.registrar(registro);
        return ResponseEntity.status(HttpStatus.CREATED).body(new EstadoCuentaResponse(alta.rol(), alta.estado()));
    }

    @Operation(summary = "Iniciar sesión")
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody Login login, HttpServletRequest solicitud) {
        return ResponseEntity.ok(sesiones.login(login, solicitud));
    }

    @Operation(summary = "Cerrar sesión")
    @PostMapping("/salir")
    public ResponseEntity<Void> salir(HttpServletRequest solicitud) {
        sesiones.salir(solicitud);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Consultar · perfil")
    @GetMapping("/perfil")
    public ResponseEntity<AccesoDto.Usuario> perfil(HttpServletRequest solicitud) {
        return ResponseEntity.ok(sesiones.perfil(solicitud));
    }

    @Operation(summary = "Actualizar · perfil")
    @PutMapping("/perfil")
    public ResponseEntity<AccesoDto.Usuario> perfil(HttpServletRequest solicitud, @Valid @RequestBody Perfil datos) {
        return ResponseEntity.ok(sesiones.perfil(solicitud, datos));
    }

    @Operation(summary = "Consultar · sesiones")
    @GetMapping("/sesiones")
    public ResponseEntity<List<SesionActiva>> sesiones(HttpServletRequest solicitud) {
        return ResponseEntity.ok(sesiones.sesiones(solicitud));
    }




    @Operation(summary = "Actualizar · cambiar estado")
    @PutMapping("/usuarios/{id}/estado")
    public ResponseEntity<Void> cambiarEstado(@PathVariable long id, @Valid @RequestBody Estado estado, HttpServletRequest solicitud) {
        sesiones.cambiarEstado(id, estado, solicitud);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Actualizar · restablecer clave")
    @PutMapping("/usuarios/{id}/clave")
    public ResponseEntity<Void> restablecerClave(@PathVariable long id, @Valid @RequestBody NuevaClave clave,
            HttpServletRequest solicitud) {
        sesiones.restablecerClave(id, clave, solicitud);
        return ResponseEntity.noContent().build();
    }


    @Operation(summary = "Consultar · usuarios")
    @GetMapping("/usuarios")
    public ResponseEntity<List<AccesoDto.Usuario>> usuarios() {
        return ResponseEntity.ok(acceso.usuarios());
    }

    @Operation(summary = "Crear cuenta para un empleado")
    @PostMapping("/usuarios/empleados")
    public ResponseEntity<AccesoDto.Alta> registrarEmpleado(@Valid @RequestBody CuentaEmpleado datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                acceso.registrarEmpleado(datos.empleado(), datos.correo(), datos.clave(), datos.rol(), datos.estado()));
    }


    @Operation(summary = "Actualizar · asignar")
    @PutMapping("/usuarios/{id}")
    public ResponseEntity<Void> asignar(@PathVariable long id, @Valid @RequestBody Rol rol, HttpServletRequest solicitud) {
        sesiones.asignar(id, rol, solicitud);
        return ResponseEntity.noContent().build();
    }


    /** Los tres roles fijos, con lo que permite cada uno. */
    @Operation(summary = "Consultar · roles")
    @GetMapping("/roles")
    public ResponseEntity<List<AccesoDto.Rol>> roles() {
        return ResponseEntity.ok(acceso.roles());
    }

}
