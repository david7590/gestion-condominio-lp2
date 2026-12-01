package condominio.services;

import condominio.entities.Incidencia;
import condominio.repositories.CondominioRepository;
import condominio.repositories.GastoRepository;
import condominio.repositories.IncidenciaRepository;
import condominio.repositories.UnidadRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.stereotype.Service;

@Service
public class IncidenciaService extends CrudService<Incidencia> {
    private final CondominioRepository condominios;
    private final GastoRepository gastos;
    private final UnidadRepository unidades;

    public IncidenciaService(IncidenciaRepository repo, CondominioRepository condominios, GastoRepository gastos,
            UnidadRepository unidades) {
        super(repo, "Incidencia");
        this.condominios = condominios;
        this.gastos = gastos;
        this.unidades = unidades;
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public java.util.List<condominio.dto.IncidenciaResponse> listarVista(boolean recepcion) {
        return listar().stream().map(fila -> vista(fila, recepcion)).toList();
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public condominio.dto.IncidenciaResponse obtenerVista(Long id, boolean recepcion) {
        return vista(buscarPorId(id), recepcion);
    }

    @org.springframework.transaction.annotation.Transactional
    public condominio.dto.IncidenciaResponse guardarVista(Long id, condominio.dto.IncidenciaRequest datos, boolean recepcion) {
        if (recepcion && datos.gasto != null) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN,
                    "Recepción no puede asociar gastos");
        }
        var incidencia = condominio.mappers.ModelosApi.modelo(datos);
        incidencia.setId(id);
        if (recepcion && id != null) incidencia.setGasto(buscarPorId(id).getGasto());
        return vista(guardar(incidencia), recepcion);
    }

    private condominio.dto.IncidenciaResponse vista(Incidencia entidad, boolean recepcion) {
        var dto = condominio.mappers.ModelosApi.respuesta(entidad);
        if (!recepcion) return dto;
        return new condominio.dto.IncidenciaResponse(dto.id(), dto.condominio(), dto.unidad(), null, dto.titulo(),
                dto.ubicacion(), dto.descripcion(), dto.encargado(), dto.prioridad(), dto.estado(),
                dto.registrada(), dto.cerrada());
    }

    @Override
    protected void preparar(Incidencia incidencia, Incidencia anterior) {
        incidencia.setCondominio(referencia(condominios, incidencia.getCondominio(), "condominio", true));
        incidencia.setUnidad(referencia(unidades, incidencia.getUnidad(), "unidad", false));
        if (incidencia.getUnidad() != null && !incidencia.getUnidad().getBloque().getCondominio().getId()
                .equals(incidencia.getCondominio().getId())) {
            throw new IllegalArgumentException("La unidad debe pertenecer al mismo condominio");
        }
        incidencia.setGasto(referencia(gastos, incidencia.getGasto(), "gasto asociado", false));
        if (incidencia.getGasto() != null && !incidencia.getGasto().getPeriodo().getCondominio().getId()
                .equals(incidencia.getCondominio().getId())) {
            throw new IllegalArgumentException("El gasto asociado debe pertenecer al mismo condominio");
        }
        var ahora = LocalDateTime.now(ZoneId.of("America/Lima"));
        incidencia.setRegistrada(anterior == null ? ahora : anterior.getRegistrada());
        incidencia.setCerrada(incidencia.getEstado() == 3
                ? (anterior != null && anterior.getCerrada() != null ? anterior.getCerrada() : ahora) : null);
    }
}
