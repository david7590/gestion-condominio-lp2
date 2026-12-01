package condominio.services;

import condominio.dto.PersonaDniResponse;
import condominio.exception.RecursoNoEncontradoException;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ConsultaDniService {
    private final RestClient cliente;
    private final String ruta;
    private final boolean configurado;

    public ConsultaDniService(@Value("${personas.api.url}") String url,
                              @Value("${personas.api.ruta}") String ruta,
                              @Value("${personas.api.token}") String token) {
        this.ruta = ruta;
        this.configurado = !url.isBlank();
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        var builder = RestClient.builder().requestFactory(factory);
        if (configurado) builder.baseUrl(url);
        if (!token.isBlank()) builder.defaultHeaders(cabeceras -> cabeceras.setBearerAuth(token));
        this.cliente = builder.build();
    }

    public PersonaDniResponse consultar(String dni) {
        if (!dni.matches("[0-9]{8}")) {
            throw new IllegalArgumentException("El DNI debe contener ocho dígitos");
        }
        if (!configurado) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "La consulta de DNI aún no está configurada. Puedes registrar la ficha manualmente.");
        }
        try {
            var persona = cliente.get().uri(ruta, dni).retrieve().body(PersonaExterna.class);
            if (persona == null || !dni.equals(persona.dni()) || persona.nombres() == null || persona.apellidos() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La API de personas devolvió datos incompletos");
            }
            return new PersonaDniResponse(persona.dni(), persona.nombres(), persona.apellidos());
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new RecursoNoEncontradoException("DNI no encontrado en la API de personas");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La API de personas rechazó la consulta", ex);
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "La consulta de DNI no está disponible. Puedes registrar la ficha manualmente.", ex);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La API de personas no respondió correctamente", ex);
        }
    }

    private record PersonaExterna(String dni, String nombres, String apellidos) {}
}
