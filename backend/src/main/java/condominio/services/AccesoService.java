package condominio.services;

import condominio.dto.AccesoDto.*;
import condominio.exception.RecursoNoEncontradoException;
import condominio.repositories.UsuarioRepository;
import condominio.repositories.PersonaRepository;
import condominio.entities.CodigosEstado;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import condominio.repositories.CuentaJdbcRepository;
import condominio.repositories.CuentaJdbcRepository.Credencial;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cuentas de usuario. Las cuentas administrativas se guardan sin ficha de persona.
 * Estados: PENDIENTE (se registró y espera aprobación), ACTIVO o INACTIVO.
 * Roles fijos: ADMIN, OPERADOR y CONSULTA (tabla rol).
 */
@Service
public class AccesoService {
    /** Lo que puede hacer cada rol. BORRAR incluye revertir liquidaciones; GESTIONAR_ACCESOS, las cuentas. */
    private static final Map<String, Set<String>> PERMISOS = Map.of(
            "ADMIN", Set.of("LEER", "ESCRIBIR", "BORRAR", "GESTIONAR_ACCESOS", "LIMPIEZA"),
            "OPERADOR", Set.of("LEER:unidad", "LEER:persona", "LEER:unidad_persona", "LEER:periodo",
                    "LEER:recibo", "LEER:pago", "LEER:gasto", "LEER:categoria_gasto", "LEER:proveedor",
                    "LEER:incidencia", "LEER:reportes", "ESCRIBIR:unidad", "ESCRIBIR:persona",
                    "ESCRIBIR:unidad_persona", "ESCRIBIR:periodo", "ESCRIBIR:recibo", "ESCRIBIR:pago",
                    "ESCRIBIR:gasto", "ESCRIBIR:categoria_gasto", "ESCRIBIR:proveedor", "ESCRIBIR:incidencia", "LIMPIEZA"),
            "CONSULTA", Set.of("LEER:reportes", "LEER:recibo", "LEER:pago", "LEER:gasto", "LEER:bitacora"),
            "RECEPCION", Set.of("LEER:unidad", "LEER:area_comun", "LEER:incidencia", "LEER:persona", "LEER:unidad_persona",
                    "ESCRIBIR:persona", "ESCRIBIR:unidad_persona", "ESCRIBIR:incidencia"),
            "LIMPIEZA", Set.of("SESION", "LEER:unidad", "LIMPIEZA"),
            "RESIDENTE", Set.of("LEER:unidad", "LEER:recibo", "LEER:pago", "LEER:incidencia", "ESCRIBIR:pago", "ESCRIBIR:incidencia"),
            "PROPIETARIO", Set.of("LEER:unidad", "LEER:recibo", "LEER:pago", "LEER:incidencia", "ESCRIBIR:pago", "ESCRIBIR:incidencia"));

    private final CuentaJdbcRepository jdbc;
    private final UsuarioRepository cuentas;
    private final PersonaRepository personas;
    private final TipoDocumentoService tipos;
    private final Validator validador;
    private final String codigoInicial;
    private final String hashAuxiliar = Claves.guardar(Claves.token());

    public AccesoService(CuentaJdbcRepository jdbc, TipoDocumentoService tipos, Validator validador,
            UsuarioRepository cuentas, PersonaRepository personas,
            @Value("${CONDOMINIO_CODIGO_INICIAL:}") String codigoConfigurado) {
        this.jdbc = jdbc;
        this.cuentas = cuentas;
        this.personas = personas;
        this.tipos = tipos;
        this.validador = validador;
        if (!codigoConfigurado.isEmpty() && codigoConfigurado.length() < 24) {
            throw new IllegalArgumentException("CONDOMINIO_CODIGO_INICIAL requiere al menos 24 caracteres");
        }
        codigoInicial = codigoConfigurado.isEmpty() ? Claves.token() : codigoConfigurado;
    }

    @Bean
    ApplicationRunner mostrarConfiguracionInicial() {
        return args -> {
            if (contarAdministradores() == 0) {
                System.out.println("Código para registrar la primera cuenta administradora: " + codigoInicial);
            }
        };
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Alta registrar(Registro registro) {
        String correo = normalizar(registro.correo());
        String codigo = registro.codigo();
        if (codigo != null && !codigo.isBlank()) {
            bloquearRolAdmin();
            if (contarAdministradores() != 0 || !Claves.igual(codigoInicial, codigo)) {
                throw new IllegalArgumentException("El código inicial no es válido o ya se configuró un administrador");
            }
            return crearCuenta(null, correo, registro.clave(), "ADMIN", "ACTIVO");
        }

        if (!validador.validate(registro, DatosPersonales.class).isEmpty()) {
            throw new IllegalArgumentException("Revisa los nombres, apellidos, documento y teléfono del registro");
        }
        String documento = registro.nroDocumento().strip().toUpperCase(Locale.ROOT);
        tipos.validar(registro.tipoDocumento(), documento);
        long persona = personaParaRegistro(registro, documento, correo);
        return crearCuenta(persona, correo, registro.clave(), "RESIDENTE", "PENDIENTE");
    }

    private Alta crearCuenta(Long persona, String correo, String clave, String rol, String estado) {
        if (cuentas.existsByCorreoIgnoreCase(correo)) {
            throw new IllegalStateException("El correo ya está registrado");
        }
        var ficha = persona == null ? null : personas.findById(persona).orElseThrow(() ->
                new RecursoNoEncontradoException("La persona asociada no existe"));
        var nombre = ficha == null ? "Administrador" : ficha.getNombres() + " " + ficha.getApellidos();
        var cuenta = new condominio.entities.Usuario(ficha, nombre, correo, Claves.guardar(clave), rol, codigoEstado(estado));
        return new Alta(cuentas.saveAndFlush(cuenta).getId(), rol, estado);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Alta registrarEmpleado(long empleado, String correo, String clave, String rol, String estado) {
        if ("ADMIN".equals(rol) || rol(rol).isEmpty()) {
            throw new IllegalArgumentException("Elige un rol no administrativo para la cuenta vinculada");
        }
        long persona = jdbc.personaDeEmpleado(empleado)
                .orElseThrow(() -> new RecursoNoEncontradoException("El empleado activo no existe"));
        if (cuentas.existsByPersonaId(persona)) {
            throw new IllegalStateException("El empleado ya tiene una cuenta");
        }
        String email = normalizar(correo);
        jdbc.actualizarCorreoPersona(persona, email);
        return crearCuenta(persona, email, clave, rol, estado);
    }

    private long personaParaRegistro(Registro registro, String documento, String correo) {
        var existente = jdbc.fichaPorDocumentoBloqueada(registro.tipoDocumento(), documento);
        if (existente.isPresent()) {
            var persona = existente.get();
            if (persona.correo() == null || !correo.equals(normalizar(persona.correo()))) {
                throw new IllegalArgumentException("No se pudo vincular la identidad. Solicita al administrador que revise tus datos");
            }
            return persona.id();
        }
        return jdbc.crearFicha(registro, documento, correo);
    }

    public Optional<Ingreso> autenticar(String correo, String clave) {
        var cuenta = jdbc.credencial(normalizar(correo));
        boolean coincide = Claves.coincide(clave, cuenta.map(Credencial::hash).orElse(hashAuxiliar));
        return coincide ? cuenta.map(c -> new Ingreso(c.id(), c.version(), c.estado())) : Optional.empty();
    }

    public Optional<Usuario> usuario(long id) {
        return jdbc.usuario(id);
    }

    public Set<String> permisos(String rol) {
        return PERMISOS.getOrDefault(rol, Set.of());
    }

    public List<Rol> roles() {
        return jdbc.roles();
    }

    public Optional<Rol> rol(String codigo) {
        return jdbc.rol(codigo);
    }

    public List<Usuario> usuarios() {
        return jdbc.usuarios();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void asignarRol(long id, String rol) {
        bloquearRolAdmin();
        if (rol(rol).isEmpty()) {
            throw new IllegalArgumentException("El rol no existe");
        }
        Usuario usuario = usuario(id).orElseThrow(() -> new RecursoNoEncontradoException("La cuenta no existe"));
        if ("ADMIN".equals(usuario.rol()) && "ACTIVO".equals(usuario.estado()) && !"ADMIN".equals(rol) && contarAdministradores() == 1) {
            throw new IllegalStateException("Debe quedar al menos un administrador");
        }
        if (rol.equals(usuario.rol())) return;
        if ("ADMIN".equals(rol)) {
            jdbc.convertirEnAdmin(id, rol);
        } else if ("ADMIN".equals(usuario.rol())) {
            Long persona = jdbc.personaPorCorreoBloqueada(usuario.correo())
                    .orElseThrow(() -> new IllegalStateException("El nuevo rol requiere una ficha de persona con el correo de la cuenta"));
            int actualizado = jdbc.vincularPersona(id, rol, persona, usuario.correo());
            if (actualizado == 0) throw new IllegalStateException("El correo de la cuenta cambió. Intenta de nuevo");
        } else {
            jdbc.actualizarRol(id, rol);
        }
    }

    public void registrarEntrada(long id) {
        jdbc.registrarEntrada(id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Usuario cambiarPerfil(long id, String correo, String actual, String nueva) {
        Long persona = jdbc.bloquearPersonaDeCuenta(id).orElse(null);
        var cuenta = jdbc.bloquearCuentaActiva(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La cuenta no está disponible"));
        if (!Objects.equals(persona, cuenta.persona())) {
            throw new IllegalStateException("Cambió el vínculo de la cuenta. Intenta de nuevo");
        }
        if (!Claves.coincide(actual, cuenta.hash())) throw new IllegalArgumentException("La contraseña actual no coincide");
        if (persona == null) {
            jdbc.actualizarCorreoCuenta(id, normalizar(correo));
        } else {
            jdbc.actualizarCorreoPersona(persona, normalizar(correo));
        }
        if (nueva != null && !nueva.isEmpty()) {
            jdbc.actualizarClave(id, Claves.guardar(nueva));
        }
        return usuario(id).orElseThrow();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cambiarEstado(long id, String estado) {
        bloquearRolAdmin();
        Usuario usuario = usuario(id).orElseThrow(() -> new RecursoNoEncontradoException("La cuenta no existe"));
        if (estado.equals(usuario.estado())) return;
        // PENDIENTE -> ACTIVO es aprobar la cuenta; ACTIVO <-> INACTIVO es quitar o devolver el acceso
        if ("INACTIVO".equals(estado) && "ADMIN".equals(usuario.rol()) && contarAdministradores() == 1) {
            throw new IllegalStateException("Debe quedar al menos un administrador activo");
        }
        jdbc.actualizarEstado(id, codigoEstado(estado));
    }

    @Transactional
    public void restablecerClave(long id, String clave) {
        int cambiado = jdbc.actualizarClave(id, Claves.guardar(clave));
        if (cambiado == 0) throw new RecursoNoEncontradoException("La cuenta no existe");
    }

    private void bloquearRolAdmin() {
        jdbc.bloquearRol("ADMIN").orElseThrow();
    }

    private long contarAdministradores() {
        return jdbc.contarAdministradores();
    }

    private static byte codigoEstado(String estado) {
        return CodigosEstado.codigo(CodigosEstado.CUENTA, estado);
    }

    private String normalizar(String correo) {
        return correo.strip().toLowerCase(Locale.ROOT);
    }

    public record Ingreso(long id, long version, String estado) {}



}
