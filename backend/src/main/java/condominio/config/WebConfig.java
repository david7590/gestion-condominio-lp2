package condominio.config;

import condominio.services.SesionService;

import condominio.dto.AccesoDto;

import condominio.controllers.AccesoController;
import condominio.services.BitacoraService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Avisos de cambios en vivo y entrada al sitio. */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private static final Set<String> ESCRITURAS = Set.of("POST", "PUT", "PATCH", "DELETE");
    private final CambiosEnVivo cambios;
    private final BitacoraService bitacora;

    public WebConfig(CambiosEnVivo cambios, BitacoraService bitacora) {
        this.cambios = cambios;
        this.bitacora = bitacora;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void afterCompletion(HttpServletRequest solicitud, HttpServletResponse respuesta,
                    Object controlador, Exception error) {
                if (error == null && ESCRITURAS.contains(solicitud.getMethod())
                        && respuesta.getStatus() >= 200 && respuesta.getStatus() < 300) {
                    // El controlador ya terminó y la transacción de escritura cerró con éxito.
                    String ruta = solicitud.getServletPath();
                    if (!Set.of("/api/acceso/login", "/api/acceso/salir").contains(ruta)
                            && solicitud.getAttribute(SesionService.ACTOR) instanceof AccesoDto.Usuario actor) {
                        try {
                            bitacora.registrar(actor, solicitud.getMethod(), ruta, respuesta.getStatus(),
                                    (Long) solicitud.getAttribute(AuditoriaCambios.REGISTRO),
                                    solicitud.getAttribute(AuditoriaCambios.CAMBIOS), solicitud.getParameter("condominio"));
                        } catch (DataAccessException ex) {
                            LoggerFactory.getLogger(WebConfig.class).warn("No se registró una operación en la bitácora: {}", ruta);
                        }
                    }
                    cambios.avisar();
                }
            }
        }).addPathPatterns("/api/**").excludePathPatterns("/api/cambios");
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addRedirectViewController("/", "/login.html");
        registry.addViewController("/login.html").setViewName("forward:/index.html");
        registry.addViewController("/inicio.html").setViewName("forward:/dashboard.html");
        registry.addRedirectViewController("/registro.html", "/login.html?registro=1");
        registry.addRedirectViewController("/accesos.html", "/usuario.html");
        registry.addRedirectViewController("/perfil.html", "/configuracion.html");
    }
}
