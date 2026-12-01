package condominio.config;

import condominio.dto.AccesoDto;

import static condominio.services.SesionService.CSRF;
import static condominio.services.SesionService.VERSION;
import static condominio.services.SesionService.ACTOR;
import static condominio.services.SesionService.SESION_ID;

import condominio.services.AccesoService;
import condominio.dto.ErrorResponse;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;
import condominio.services.Claves;
import condominio.services.ModuloAcceso;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class FiltroAcceso extends OncePerRequestFilter {
    private static final Set<String> ESCRITURAS = Set.of("POST", "PUT", "PATCH", "DELETE");
    private final ConcurrentHashMap<String, Integer> intentos = new ConcurrentHashMap<>();
    private final AccesoService acceso;

    private final JsonMapper json;

    public FiltroAcceso(AccesoService acceso, JsonMapper json) {
        this.acceso = acceso;
        this.json = json;
    }

    @Scheduled(fixedRate = 60000)
    void reiniciarLimite() {
        intentos.clear();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest solicitud, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        String ruta = solicitud.getServletPath();
        String metodo = solicitud.getMethod();
        if (solicitud.getRequestURI().contains(";") || solicitud.getRequestURI().contains("//")) {
            error(solicitud, respuesta, 400, "Ruta inválida");
            return;
        }
        boolean lectura = "GET".equals(metodo) || "HEAD".equals(metodo);
        boolean escritura = ESCRITURAS.contains(metodo);
        boolean api = ruta.startsWith("/api/");
        boolean entrada = "POST".equals(metodo) && Set.of("/api/acceso/login", "/api/acceso/registro").contains(ruta);
        boolean salida = "POST".equals(metodo) && "/api/acceso/salir".equals(ruta);
        boolean sesionPublica = lectura && Set.of("/api/acceso/sesion", "/api/acceso/tipos-documento").contains(ruta);
        boolean recursoPublico = lectura && (ruta.startsWith("/css/") || ruta.startsWith("/js/")
                || Set.of("/", "/index.html", "/login.html", "/registro.html", "/favicon.ico").contains(ruta));

        boolean documentos = lectura && (ruta.equals("/swagger-ui.html") || ruta.startsWith("/swagger-ui/")
                || ruta.equals("/v3/api-docs") || ruta.equals("/v3/api-docs.yaml") || ruta.equals("/v3/api-docs/swagger-config"));
        recursoPublico = recursoPublico || documentos;

        if (!recursoPublico) respuesta.setHeader("Cache-Control", "no-store");
        respuesta.setHeader("X-Content-Type-Options", "nosniff");
        respuesta.setHeader("X-Frame-Options", "DENY");

        var sesion = solicitud.getSession(false);
        Long id = sesion == null ? null : (Long) sesion.getAttribute(SESION_ID);
        boolean entradaAnonima = entrada && id == null;
        if (entradaAnonima && !csrfValido(solicitud, sesion)) {
            error(solicitud, respuesta, 403, "La sesión cambió. Vuelve a cargar antes de intentar de nuevo");
            return;
        }

        if (entrada && intentos.merge(solicitud.getRemoteAddr(), 1, Integer::sum) > 20) {
            respuesta.setHeader("Retry-After", "60");
            error(solicitud, respuesta, 429, "Demasiados intentos. Intenta de nuevo en un minuto");
            return;
        }

        if (recursoPublico || sesionPublica || entradaAnonima) {
            cadena.doFilter(solicitud, respuesta);
            return;
        }

        AccesoDto.Usuario usuario;
        try {
            usuario = id == null ? null : acceso.usuario(id).filter(u -> "ACTIVO".equals(u.estado())
                    && Long.valueOf(u.versionSesion()).equals(sesion.getAttribute(VERSION))).orElse(null);
        } catch (DataAccessResourceFailureException ex) {
            error(solicitud, respuesta, 503, "La base de datos no está disponible. Vuelve a intentarlo.");
            return;
        }
        if (usuario == null) {
            if (id != null) sesion.invalidate();
            if (api) error(solicitud, respuesta, 401, "Inicia sesión para continuar");
            else respuesta.sendRedirect("/login.html");
            return;
        }
        if (escritura && !csrfValido(solicitud, sesion)) {
            error(solicitud, respuesta, 403, "La sesión cambió. Vuelve a cargar antes de intentar de nuevo");
            return;
        }
        solicitud.setAttribute(ACTOR, usuario);
        if (salida) {
            cadena.doFilter(solicitud, respuesta);
            return;
        }
        if (("DELETE".equals(metodo) && !"ADMIN".equals(usuario.rol())) || (escritura && "CONSULTA".equals(usuario.rol()))) {
            error(solicitud, respuesta, 403, "Tu rol no permite esta operación");
            return;
        }
        var permisos = acceso.permisos(usuario.rol());
        if (permisos.isEmpty()) {
            error(solicitud, respuesta, 403, "La cuenta no tiene permisos");
            return;
        }
        if ("PUT".equals(metodo) && (ruta.matches("/api/unidades/[0-9]+/limpieza") || ruta.equals("/api/unidades/limpieza-lote"))) {
            if (permisos.contains("LIMPIEZA")) cadena.doFilter(solicitud, respuesta);
            else error(solicitud, respuesta, 403, "Tu rol no permite actualizar la limpieza");
            return;
        }
        if ("LIMPIEZA".equals(usuario.rol()) || Set.of("PROPIETARIO", "RESIDENTE").contains(usuario.rol())) {
            boolean propietario = Set.of("PROPIETARIO", "RESIDENTE").contains(usuario.rol());
            boolean permitida = lectura && (Set.of("/unidad.html", "/api/unidades/visibles").contains(ruta)
                    || propietario && Set.of("/recibo.html", "/pago.html", "/incidencia.html",
                            "/api/propietario/recibos", "/api/propietario/pagos", "/api/propietario/incidencias").contains(ruta));
            boolean altaPropia = propietario && "POST".equals(metodo) &&
                    (Set.of("/api/propietario/pagos", "/api/propietario/incidencias").contains(ruta)
                            || ruta.matches("/api/propietario/pagos/[0-9]+/comprobante"));
            if (permitida || altaPropia) cadena.doFilter(solicitud, respuesta);
            else error(solicitud, respuesta, 403, "Tu rol no permite esta operación");
            return;
        }
        // Catálogos para referencias en formularios y para el selector. No abren las vistas de administración.
        if (lectura && (Set.of("ADMIN", "OPERADOR").contains(usuario.rol()) &&
                Set.of("/api/condominios", "/api/bloques").contains(ruta)
                || "RECEPCION".equals(usuario.rol()) && "/api/condominios".equals(ruta))) {
            cadena.doFilter(solicitud, respuesta);
            return;
        }
        if (lectura && Set.of("/inicio.html", "/dashboard.html", "/api/panel/plano", "/api/panel/unidades", "/api/cambios", "/api/unidades/visibles").contains(ruta)) {
            cadena.doFilter(solicitud, respuesta);
            return;
        }
        if (("/api/contactos/whatsapp".equals(ruta) && lectura)
                || ("/api/bitacora/whatsapp-evento".equals(ruta) && "POST".equals(metodo))) {
            if (ModuloAcceso.PERSONAS.permite(permisos, "LEER")
                    || (!lectura && ModuloAcceso.EMPLEADOS.permite(permisos, "LEER"))) {
                cadena.doFilter(solicitud, respuesta);
            } else error(solicitud, respuesta, 403, "Tu rol no permite esta operación");
            return;
        }
        if (ruta.startsWith("/api/configuracion/")) {
            if (permisos.contains("GESTIONAR_ACCESOS")) cadena.doFilter(solicitud, respuesta);
            else error(solicitud, respuesta, 403, "Tu rol no permite esta operación");
            return;
        }
        if (ruta.startsWith("/api/correos/") || ruta.equals("/api/acceso/perfil")
                || (lectura && Set.of("/accesos.html", "/perfil.html").contains(ruta))) {
            if (permisos.contains("GESTIONAR_ACCESOS")) cadena.doFilter(solicitud, respuesta);
            else error(solicitud, respuesta, 403, "Tu rol no permite esta operación");
            return;
        }
        boolean borra = "DELETE".equals(metodo)
                || ("POST".equals(metodo) && ruta.matches("/api/periodos/[^/]+/revertir"));
        String permiso = ruta.startsWith("/api/acceso/") || "/accesos.html".equals(ruta)
                ? "GESTIONAR_ACCESOS" : borra ? "BORRAR" : escritura ? "ESCRIBIR" : "LEER";
        var modulo = ModuloAcceso.paraRuta(ruta);
        boolean gestionAcceso = (api && ruta.startsWith("/api/acceso/")) || "/accesos.html".equals(ruta);
        if (modulo == null ? !(gestionAcceso && permisos.contains("GESTIONAR_ACCESOS")) : !modulo.permite(permisos, permiso)) {
            error(solicitud, respuesta, 403, "Tu rol no permite esta operación");
            return;
        }
        cadena.doFilter(solicitud, respuesta);
    }

    private boolean csrfValido(HttpServletRequest solicitud, jakarta.servlet.http.HttpSession sesion) {
        return sesion != null && Claves.igual((String) sesion.getAttribute(CSRF), solicitud.getHeader("X-CSRF-Token"));
    }

    private void error(HttpServletRequest solicitud, HttpServletResponse respuesta, int codigo, String mensaje) throws IOException {
        respuesta.setStatus(codigo);
        respuesta.setContentType("application/json;charset=UTF-8");
        var estado = HttpStatus.valueOf(codigo);
        json.writeValue(respuesta.getWriter(), new ErrorResponse(Instant.now(), codigo,
                estado.getReasonPhrase(), mensaje, solicitud.getRequestURI(), null));
    }
}
