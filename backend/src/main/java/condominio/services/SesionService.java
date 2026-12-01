package condominio.services;

import condominio.dto.AccesoDto;
import condominio.dto.LoginResponse;
import condominio.dto.SesionDto.*;
import condominio.dto.SesionResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SesionService {
    public static final String SESION_ID = "usuarioId";
    public static final String CSRF = "csrf";
    public static final String VERSION = "versionSesion";
    public static final String ACTOR = "actorAuditoria";
    private final AccesoService acceso;
    private final ConcurrentHashMap<String, HttpSession> sesiones = new ConcurrentHashMap<>();

    public SesionService(AccesoService acceso) {
        this.acceso = acceso;
    }

    public SesionResponse sesion(HttpServletRequest solicitud) {
        var sesion = solicitud.getSession();
        synchronized (sesion) {
            if (sesion.getAttribute(CSRF) == null) sesion.setAttribute(CSRF, Claves.token());
        }
        Long id = (Long) sesion.getAttribute(SESION_ID);
        var usuario = id == null ? null : acceso.usuario(id).filter(u -> "ACTIVO".equals(u.estado())
                && Long.valueOf(u.versionSesion()).equals(sesion.getAttribute(VERSION))).orElse(null);
        if (id != null && usuario == null) {
            sesion.invalidate();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida");
        }
        var permisos = usuario == null ? java.util.Set.<String>of() : acceso.permisos(usuario.rol());
        var modulos = Arrays.stream(ModuloAcceso.values()).filter(m -> m.permite(permisos, "LEER"))
                .map(m -> new SesionResponse.Modulo(m.id(), m.pagina(), m.nombre(),
                        m.editable() && m.permite(permisos, "ESCRIBIR"))).toList();
        String rol = usuario == null ? "" : usuario.rol();
        String nombreRol = usuario == null ? "" : acceso.rol(rol).map(AccesoDto.Rol::nombre).orElse(rol);
        return new SesionResponse(modulos, usuario == null ? 0L : usuario.id(), nombreRol,
                (String) sesion.getAttribute(CSRF), usuario != null, usuario == null ? "" : usuario.nombre(),
                rol, permisos.stream().sorted().toList());
    }

    public LoginResponse login(Login login, HttpServletRequest solicitud) {
        var ingreso = acceso.autenticar(login.correo(), login.clave()).orElse(null);
        if (ingreso == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        if ("PENDIENTE".equals(ingreso.estado())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu cuenta está pendiente: un administrador debe aprobarla en Usuarios y accesos");
        }
        if ("INACTIVO".equals(ingreso.estado())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu cuenta está desactivada. Pide a un administrador que la active");
        }
        var usuario = acceso.usuario(ingreso.id()).filter(u -> u.versionSesion() == ingreso.version()).orElse(null);
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        sesiones.remove(solicitud.getSession().getId());
        solicitud.changeSessionId();
        var sesion = solicitud.getSession();
        acceso.registrarEntrada(usuario.id());
        sesion.setAttribute(SESION_ID, usuario.id());
        sesion.setAttribute(VERSION, usuario.versionSesion());
        sesion.setAttribute(CSRF, Claves.token());
        sesiones.put(sesion.getId(), sesion);
        solicitud.setAttribute(ACTOR, usuario);
        return new LoginResponse(usuario.rol());
    }

    public void salir(HttpServletRequest solicitud) {
        var sesion = solicitud.getSession(false);
        if (sesion != null) {
            sesiones.remove(sesion.getId());
            sesion.invalidate();
        }
    }

    public AccesoDto.Usuario perfil(HttpServletRequest solicitud) {
        return acceso.usuario(idActual(solicitud)).orElseThrow();
    }

    public AccesoDto.Usuario perfil(HttpServletRequest solicitud, Perfil datos) {
        var usuario = acceso.cambiarPerfil(idActual(solicitud), datos.correo(), datos.claveActual(), datos.claveNueva());
        if (datos.claveNueva() != null) {
            sesiones.remove(solicitud.getSession().getId());
            solicitud.changeSessionId();
            solicitud.getSession().setAttribute(VERSION, usuario.versionSesion());
            solicitud.getSession().setAttribute(CSRF, Claves.token());
            sesiones.put(solicitud.getSession().getId(), solicitud.getSession());
        }
        return usuario;
    }

    public List<SesionActiva> sesiones(HttpServletRequest solicitud) {
        depurarSesiones();
        var usuarios = acceso.usuarios().stream().collect(Collectors.toMap(AccesoDto.Usuario::id, Function.identity()));
        var actual = solicitud.getSession(false).getId();
        var activas = new java.util.ArrayList<SesionActiva>();
        sesiones.forEach((clave, sesion) -> {
            try {
                var usuario = usuarios.get((Long) sesion.getAttribute(SESION_ID));
                if (usuario != null && "ACTIVO".equals(usuario.estado())
                        && Long.valueOf(usuario.versionSesion()).equals(sesion.getAttribute(VERSION))) {
                    activas.add(new SesionActiva(usuario.correo(), usuario.rol(), Instant.ofEpochMilli(sesion.getCreationTime()),
                            Instant.ofEpochMilli(sesion.getLastAccessedTime()), actual.equals(clave)));
                }
            } catch (IllegalStateException ex) {
                sesiones.remove(clave, sesion);
            }
        });
        activas.sort(java.util.Comparator.comparing(SesionActiva::actual).reversed()
                .thenComparing(SesionActiva::actividad, java.util.Comparator.reverseOrder()));
        return activas;
    }

    public void cambiarEstado(long id, Estado estado, HttpServletRequest solicitud) {
        exigirOtraCuenta(id, solicitud);
        acceso.cambiarEstado(id, estado.estado());
    }

    public void restablecerClave(long id, NuevaClave clave, HttpServletRequest solicitud) {
        if (id == idActual(solicitud)) throw new IllegalArgumentException("Para cambiar tu propia clave, usa Mi perfil");
        acceso.restablecerClave(id, clave.clave());
    }

    public void asignar(long id, Rol rol, HttpServletRequest solicitud) {
        exigirOtraCuenta(id, solicitud);
        acceso.asignarRol(id, rol.rol());
    }

    @Scheduled(fixedDelay = 300000)
    void depurarSesiones() {
        sesiones.entrySet().removeIf(entrada -> {
            try {
                HttpSession sesion = entrada.getValue();
                int limite = sesion.getMaxInactiveInterval();
                return sesion.getAttribute(SESION_ID) == null
                        || (limite > 0 && System.currentTimeMillis() - sesion.getLastAccessedTime() >= 1000L * limite);
            } catch (IllegalStateException ex) {
                return true;
            }
        });
    }

    private long idActual(HttpServletRequest solicitud) {
        return (Long) solicitud.getSession(false).getAttribute(SESION_ID);
    }

    private void exigirOtraCuenta(long id, HttpServletRequest solicitud) {
        if (id == idActual(solicitud)) {
            throw new IllegalStateException("Otro administrador debe cambiar el rol o el estado de tu cuenta");
        }
    }
}
