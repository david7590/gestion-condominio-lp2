package condominio.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import condominio.dto.ErrorResponse;
import java.time.Instant;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Convierte las excepciones de la API REST en respuestas JSON con el código de estado HTTP correcto.
 * Aplica a todos los controladores REST del paquete controller.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final HttpServletRequest solicitud;

    public GlobalExceptionHandler(HttpServletRequest solicitud) {
        this.solicitud = solicitud;
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> estadoHttp(ResponseStatusException ex) {
        return respuesta(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), null);
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    public ResponseEntity<ErrorResponse> baseNoDisponible() {
        return respuesta(HttpStatus.SERVICE_UNAVAILABLE, "La base de datos no está disponible. Vuelve a intentarlo.", null);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> noEncontrado(RecursoNoEncontradoException ex) {
        return respuesta(HttpStatus.NOT_FOUND, ex.getMessage(), null);                // 404
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validacion(MethodArgumentNotValidException ex) {
        Map<String, String> detalles = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> detalles.put(error.getField(), error.getDefaultMessage()));
        return respuesta(HttpStatus.BAD_REQUEST, "Hay datos que no cumplen las validaciones", detalles); // 400
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> camposInvalidos(ConstraintViolationException ex) {
        Map<String, String> detalles = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> detalles.put(v.getPropertyPath().toString(), v.getMessage()));
        return respuesta(HttpStatus.BAD_REQUEST, "Hay datos que no cumplen las validaciones", detalles);
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class, MissingServletRequestPartException.class})
    public ResponseEntity<ErrorResponse> peticionIncorrecta(Exception ex) {
        String mensaje;
        if (ex instanceof IllegalArgumentException) {
            mensaje = ex.getMessage();
        } else if (ex instanceof MissingServletRequestPartException) {
            mensaje = "Seleccione el archivo a subir";
        } else {
            mensaje = "La petición no tiene un formato válido";
        }
        return respuesta(HttpStatus.BAD_REQUEST, mensaje, null);                      // 400
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> archivoGrande(MaxUploadSizeExceededException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, "El archivo es demasiado grande (máximo 5 MB)", null); // 400
    }

    @ExceptionHandler({ConflictoNegocioException.class, IllegalStateException.class})
    public ResponseEntity<ErrorResponse> reglaDeNegocio(RuntimeException ex) {
        return respuesta(HttpStatus.CONFLICT, ex.getMessage(), null);                 // 409
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> integridad(DataIntegrityViolationException ex) {
        String detalle = String.valueOf(ex.getMostSpecificCause().getMessage());
        String mensaje;
        if (detalle.contains("uk_unidad_responsable_vigente")) {
            mensaje = "El departamento ya cuenta con un responsable de pago registrado";
        } else if (detalle.contains("Cannot delete or update a parent row")) {
            mensaje = "No se puede eliminar: el registro tiene datos relacionados en otros módulos";
        } else if (detalle.contains("Duplicate entry")) {
            mensaje = "Ya existe un registro con ese valor único (documento, RUC, nombre, etc.)";
        } else if (detalle.contains("Cannot add or update a child row")) {
            mensaje = "Una de las referencias indicadas no existe";
        } else {
            mensaje = "La operación viola una restricción de la base de datos";
        }
        return respuesta(HttpStatus.CONFLICT, mensaje, null);                           // 409
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> rutaNoEncontrada() {
        return respuesta(HttpStatus.NOT_FOUND, "La ruta solicitada no existe", null);
    }

    @ExceptionHandler(org.springframework.web.ErrorResponseException.class)
    public ResponseEntity<ErrorResponse> errorWeb(org.springframework.web.ErrorResponseException ex) {
        var estado = HttpStatus.valueOf(ex.getStatusCode().value());
        return respuesta(estado, ex.getBody().getDetail(), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> inesperado(Exception ex) {
        if (ex instanceof org.springframework.web.ErrorResponse error) {
            var estado = HttpStatus.valueOf(error.getStatusCode().value());
            return respuesta(estado, error.getBody().getDetail(), null);
        }
        LOG.error("Error inesperado en {}", solicitud.getRequestURI(), ex);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado", null);
    }

    private ResponseEntity<ErrorResponse> respuesta(HttpStatus estado, String mensaje, Map<String, String> detalles) {
        var cuerpo = new ErrorResponse(Instant.now(), estado.value(), estado.getReasonPhrase(), mensaje,
                solicitud.getRequestURI(), detalles);
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
