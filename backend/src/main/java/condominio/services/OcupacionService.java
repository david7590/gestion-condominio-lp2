package condominio.services;

import condominio.dto.OcupacionDto.*;
import condominio.dto.AccesoDto;

import condominio.exception.RecursoNoEncontradoException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import condominio.repositories.OcupacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OcupacionService {
    private final OcupacionRepository registros;

    public OcupacionService(OcupacionRepository registros) {
        this.registros = registros;
    }

    public List<ResumenUnidad> listar(AccesoDto.Usuario usuario) {
        return registros.listar(usuario.id(), java.util.Set.of("PROPIETARIO", "RESIDENTE").contains(usuario.rol()), !"LIMPIEZA".equals(usuario.rol()));
    }

    public List<PlanoUnidad> plano(AccesoDto.Usuario usuario) {
        boolean finanzas = !"RECEPCION".equals(usuario.rol());
        return registros.plano(finanzas, LocalDate.now(ZoneId.of("America/Lima")));
    }

    public List<?> visibles(AccesoDto.Usuario usuario) {
        return "LIMPIEZA".equals(usuario.rol()) ? cuartosLimpieza() : listar(usuario);
    }

    public List<CuartoLimpieza> cuartosLimpieza() {
        return registros.cuartosLimpieza();
    }

    public void bloquearUnidad(long id) {
        registros.bloquearUnidad(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La unidad no existe"));
    }

    public boolean libre(long id) {
        return registros.disponibilidad(id) == 1;
    }

    @Transactional
    public void limpiar(long id, int estado) {
        bloquearUnidad(id);
        registros.limpiar(id, estado);
    }

    @Transactional
    public void limpiarLote(List<Long> ids, int estado) {
        var unidades = ids.stream().distinct().sorted().toList();
        unidades.forEach(this::bloquearUnidad);
        registros.limpiarLote(unidades, estado);
    }

}
