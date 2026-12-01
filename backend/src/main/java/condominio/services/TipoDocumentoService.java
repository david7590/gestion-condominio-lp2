package condominio.services;

import condominio.dto.TipoDocumentoDto.*;
import java.util.List;
import condominio.repositories.TipoDocumentoRepository;
import org.springframework.stereotype.Service;

@Service
public class TipoDocumentoService {
    private final TipoDocumentoRepository registros;

    public TipoDocumentoService(TipoDocumentoRepository registros) {
        this.registros = registros;
    }

    public List<Tipo> activos() {
        return registros.activos();
    }

    public void validar(String tipo, String documento) {
        if (registros.documentoValido(tipo, documento).isEmpty()) {
            throw new IllegalArgumentException("El número de documento no cumple el formato del tipo seleccionado");
        }
    }

}
