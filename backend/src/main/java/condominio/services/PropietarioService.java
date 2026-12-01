package condominio.services;

import condominio.dto.AccesoDto;

import org.springframework.transaction.annotation.Isolation;
import condominio.services.PagoService;
import condominio.services.IncidenciaService;
import condominio.dto.*;
import condominio.mappers.ModelosApi;
import condominio.entities.Residente;
import condominio.entities.Condominio;
import java.util.List;
import condominio.dto.PropietarioDto.*;
import condominio.repositories.PropietarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@org.springframework.stereotype.Service

public class PropietarioService {
    private final PropietarioRepository registros;
    private final PagoService servicioPagos;
    private final IncidenciaService servicioIncidencias;

    public PropietarioService(PropietarioRepository registros, PagoService servicioPagos, IncidenciaService servicioIncidencias) {
        this.registros = registros;
        this.servicioPagos = servicioPagos;
        this.servicioIncidencias = servicioIncidencias;
    }

    public List<ReciboPropio> recibos(AccesoDto.Usuario usuario) {
        return registros.recibos(usuario.id());
    }

    public List<PagoPropio> pagos(AccesoDto.Usuario usuario) {
        return registros.pagos(usuario.id());
    }


    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RegistroCreado registrarPago(AccesoDto.Usuario usuario,
                                          PagoRequest datos) {
        var pago = ModelosApi.modelo(datos);
        if (pago.getRecibo() == null || pago.getRecibo().getId() == null) throw fueraDeAmbito();
        Long persona = registros.personaResponsable(usuario.id(), pago.getRecibo().getId()).orElseThrow(this::fueraDeAmbito);
        var vinculada = new Residente();
        vinculada.setId(persona);
        pago.setPersona(vinculada);
        pago.setId(null);
        return new RegistroCreado(servicioPagos.solicitar(pago).getId());
    }


    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void comprobante(AccesoDto.Usuario usuario,
                            long id, MultipartFile archivo) {
        registros.pagoPropio(usuario.id(), id).orElseThrow(this::fueraDeAmbito);
        servicioPagos.subirComprobante(id, archivo);
    }

    public List<IncidenciaPropia> incidencias(AccesoDto.Usuario usuario) {
        return registros.incidencias(usuario.id());
    }


    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RegistroCreado registrarIncidencia(AccesoDto.Usuario usuario,
                                                IncidenciaRequest datos) {
        var incidencia = ModelosApi.modelo(datos);
        if (incidencia.getUnidad() == null || incidencia.getUnidad().getId() == null) throw fueraDeAmbito();
        var vinculo = registros.vinculo(usuario.id(), incidencia.getUnidad().getId()).orElseThrow(this::fueraDeAmbito);
        var condominio = new Condominio();
        condominio.setId(vinculo.condominio());
        incidencia.setId(null);
        incidencia.setCondominio(condominio);
        incidencia.setGasto(null);
        incidencia.setEncargado(null);
        incidencia.setEstado((byte) 1);
        incidencia.setUbicacion(vinculo.ubicacion());
        long id = servicioIncidencias.guardar(incidencia).getId();
        registros.registrarReportante(vinculo.persona(), id);
        return new RegistroCreado(id);
    }

    private ResponseStatusException fueraDeAmbito() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "El registro no pertenece a tu cuenta");
    }

}
