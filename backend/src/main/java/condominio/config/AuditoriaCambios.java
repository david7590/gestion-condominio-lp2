package condominio.config;

import condominio.dto.LimpiezaDto;

import condominio.dto.SesionDto;

import condominio.dto.AccesoDto;

import condominio.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/** Captura únicamente campos auditables. Los cuerpos originales y las credenciales quedan fuera. */
@ControllerAdvice
public class AuditoriaCambios extends RequestBodyAdviceAdapter implements ResponseBodyAdvice<Object> {
    public static final String CAMBIOS = AuditoriaCambios.class.getName() + ".datos";
    public static final String REGISTRO = AuditoriaCambios.class.getName() + ".id";

    @Override
    public boolean supports(MethodParameter parametro, Type tipo, Class<? extends HttpMessageConverter<?>> conversor) {
        return true;
    }

    @Override
    public Object afterBodyRead(Object cuerpo, HttpInputMessage mensaje, MethodParameter parametro,
                                Type tipo, Class<? extends HttpMessageConverter<?>> conversor) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes contexto) {
            var solicitud = contexto.getRequest();
            if (activa(solicitud)) solicitud.setAttribute(CAMBIOS, campos(cuerpo));
        }
        return cuerpo;
    }

    @Override
    public boolean supports(MethodParameter retorno, Class<? extends HttpMessageConverter<?>> conversor) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object cuerpo, MethodParameter retorno, MediaType tipo,
                                  Class<? extends HttpMessageConverter<?>> conversor,
                                  ServerHttpRequest peticion, ServerHttpResponse respuesta) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes contexto) {
            var solicitud = contexto.getRequest();
            if (activa(solicitud)) {
                Long id = switch (cuerpo) {
                    case RegistroResponse registro -> registro.id();
                    case AccesoDto.Alta alta -> alta.id();
                    case Map<?, ?> mapa when mapa.get("id") instanceof Long registro -> registro;
                    case null, default -> null;
                };
                if (id != null) solicitud.setAttribute(REGISTRO, id);
                var guardado = campos(cuerpo);
                if (!guardado.isEmpty()) solicitud.setAttribute(CAMBIOS, guardado);
            }
        }
        return cuerpo;
    }

    private static boolean activa(HttpServletRequest solicitud) {
        return solicitud.getServletPath().startsWith("/api/") &&
                switch (solicitud.getMethod()) {
                    case "POST", "PUT", "PATCH", "DELETE" -> true;
                    default -> false;
                };
    }

    private static Map<String, Object> campos(Object cuerpo) {
        var datos = new LinkedHashMap<String, Object>();
        switch (cuerpo) {
            case LimpiezaDto.Limpieza l -> datos.put("estadoLimpieza", l.estadoLimpieza());
            case LimpiezaDto.LimpiezaLote l -> {
                datos.put("unidades", l.unidades());
                datos.put("estadoLimpieza", l.estadoLimpieza());
            }
            case UnidadResponse u -> {
                datos.put("estado", u.estado());
                datos.put("estadoLimpieza", u.estadoLimpieza());
                datos.put("alicuota", u.alicuota());
                datos.put("precio", u.precio());
                datos.put("proyectada", u.proyectada());
            }
            case PagoResponse p -> {
                datos.put("recibo", p.recibo() == null ? null : p.recibo().id());
                datos.put("monto", p.monto());
                datos.put("estado", p.estado());
                datos.put("metodoPago", p.metodoPago());
            }
            case PeriodoResponse p -> {
                datos.put("estado", p.estado());
                datos.put("metodoReparto", p.metodoReparto());
                datos.put("fechaVencimiento", p.fechaVencimiento() == null ? null : p.fechaVencimiento().toString());
            }
            case GastoResponse g -> {
                datos.put("periodo", g.periodo() == null ? null : g.periodo().id());
                datos.put("categoria", g.categoria() == null ? null : g.categoria().id());
                datos.put("monto", g.monto());
            }
            case SesionDto.Estado e -> datos.put("estado", e.estado());
            case SesionDto.Rol r -> datos.put("rol", r.rol());
            case SesionDto.NuevaClave ignorada -> datos.put("claveActualizada", true);
            case SesionDto.Perfil p -> {
                datos.put("perfilActualizado", true);
                datos.put("claveActualizada", p.claveNueva() != null);
            }
            case SesionDto.CuentaEmpleado c -> {
                datos.put("empleado", c.empleado());
                datos.put("rol", c.rol());
                datos.put("estado", c.estado());
            }
            case MorasActualizadasResponse resultado ->
                datos.put("recibosActualizados", resultado.recibosActualizados());
            case null, default -> {}
        }
        datos.values().removeIf(java.util.Objects::isNull);
        return datos;
    }
}
