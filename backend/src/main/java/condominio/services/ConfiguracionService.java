package condominio.services;

import condominio.dto.ConfiguracionDto.*;
import jakarta.validation.constraints.*;
import java.util.LinkedHashMap;
import java.util.List;
import condominio.repositories.ConfiguracionRepository;
import org.springframework.transaction.annotation.Transactional;

@org.springframework.stereotype.Service
public class ConfiguracionService {
    private final ConfiguracionRepository registros;

    public ConfiguracionService(ConfiguracionRepository registros) {
        this.registros = registros;
    }

    public Cobranza cobranza(long id) {
        return registros.cobranza(id);
    }

    @Transactional
    public Cobranza guardarCobranza(long id, Cobranza regla) {
        cobranza(id);
        registros.guardarCobranza(id, regla);
        return cobranza(id);
    }

    public Plantillas plantillas() {
        var textos = new LinkedHashMap<String, String>();
        registros.plantillas().forEach(fila -> textos.put((String) fila.get("codigo"), (String) fila.get("texto")));
        return new Plantillas(textos.get("LIMPIEZA"), textos.get("MORA"), textos.get("INCIDENCIAS"), textos.get("PAGO"));
    }

    @Transactional
    public Plantillas guardarPlantillas(Plantillas textos) {
        registros.guardarPlantilla("LIMPIEZA", textos.LIMPIEZA());
        registros.guardarPlantilla("MORA", textos.MORA());
        registros.guardarPlantilla("INCIDENCIAS", textos.INCIDENCIAS());
        registros.guardarPlantilla("PAGO", textos.PAGO());
        return plantillas();
    }

    public List<Contacto> contactos(Long condominio) {
        return registros.contactos(condominio);
    }

}
