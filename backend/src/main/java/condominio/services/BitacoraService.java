package condominio.services;

import condominio.dto.AccesoDto;

import java.util.List;
import condominio.dto.BitacoraDto.Evento;
import java.util.Map;
import java.util.regex.Pattern;
import condominio.repositories.BitacoraRepository;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
public class BitacoraService {
    private static final Pattern REGISTRO = Pattern.compile("/([0-9]{1,18})(?:/|$)");
    private final BitacoraRepository registros;
    private final JsonMapper json = JsonMapper.builder().build();

    public BitacoraService(BitacoraRepository registros) {
        this.registros = registros;
    }

    public List<Evento> listar() {
        return registros.listar();
    }

    public void registrar(AccesoDto.Usuario actor, String metodo, String ruta, int estado,
                          Long idRespuesta, Object detalle, String condominio) {
        var registro = REGISTRO.matcher(ruta);
        Long id = idRespuesta != null ? idRespuesta : registro.find() ? Long.valueOf(registro.group(1)) : null;
        var partes = ruta.split("/");
        String entidad = partes[2];
        if (("propietario".equals(entidad) || "acceso".equals(entidad)) && partes.length > 3) entidad = partes[3];
        String operacion = switch (partes[partes.length - 1]) {
            case "validar" -> "VALIDAR_PAGO";
            case "rechazar" -> "RECHAZAR_PAGO";
            case "liquidar" -> "LIQUIDAR_PERIODO";
            case "revertir" -> "REVERTIR_PERIODO";
            case "cerrar" -> "CERRAR_PERIODO";
            case "limpieza", "limpieza-lote" -> "CAMBIAR_LIMPIEZA";
            case "recalcular-alicuotas" -> "RECALCULAR_ALICUOTAS";
            case "actualizar-moras" -> "ACTUALIZAR_MORAS";
            default -> switch (metodo) {
                case "POST" -> "REGISTRAR";
                case "DELETE" -> "ELIMINAR";
                default -> "ACTUALIZAR";
            };
        };
        var cambios = new java.util.LinkedHashMap<String, Object>();
        cambios.put("operacion", operacion);
        if (detalle instanceof Map<?, ?> campos && !campos.isEmpty()) cambios.put("campos", campos);
        if (condominio != null && condominio.matches("[0-9]{1,18}")) cambios.put("idCondominio", Long.valueOf(condominio));
        registros.registrar(actor.id(), actor.nombre(), operacion, metodo, ruta.substring(0, Math.min(ruta.length(), 240)), entidad, id, estado, json.writeValueAsString(cambios));
    }
}
