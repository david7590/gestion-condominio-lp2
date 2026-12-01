package condominio.services;

import condominio.entities.Residente;
import condominio.exception.ConflictoNegocioException;
import condominio.repositories.PersonaRepository;
import java.util.Locale;
import java.util.Objects;
import condominio.repositories.PersonaJdbcRepository;
import org.springframework.stereotype.Service;

@Service
public class PersonaService extends CrudService<Residente> {
    private final TipoDocumentoService tipos;
    private final PersonaRepository personas;
    private final PersonaJdbcRepository registros;

    public PersonaService(PersonaRepository repo, TipoDocumentoService tipos, PersonaJdbcRepository registros) {
        super(repo, "Persona");
        this.tipos = tipos;
        this.personas = repo;
        this.registros = registros;
    }

    @Override
    protected void preparar(Residente persona, Residente anterior) {
        String correo = persona.getCorreo();
        persona.setCorreo(correo == null || correo.isBlank() ? null : correo.strip().toLowerCase(Locale.ROOT));
        persona.setNroDocumento(persona.getNroDocumento().strip().toUpperCase(Locale.ROOT));
        if (anterior == null || !Objects.equals(persona.getTipoDocumento(), anterior.getTipoDocumento())
                || !Objects.equals(persona.getNroDocumento(), anterior.getNroDocumento())) {
            tipos.validar(persona.getTipoDocumento(), persona.getNroDocumento());
            if (personas.existsByTipoDocumentoAndNroDocumento(persona.getTipoDocumento(), persona.getNroDocumento())) {
                throw new ConflictoNegocioException("Ya existe una persona con ese documento");
            }
        }
        if (anterior != null) {
            String correoAnterior = registros.correoBloqueado(anterior.getId());
            if (!Objects.equals(correoAnterior, persona.getCorreo()) && registros.cuentaBloqueada(anterior.getId())) {
                throw new IllegalStateException("El correo de una cuenta vinculada se cambia desde Mi perfil");
            }
        }
    }

    /**
     * Una persona con cuenta de usuario no se elimina desde Personas (tampoco uno mismo):
     * la cuenta se desactiva en Usuarios y accesos. Si aparece en otros módulos, se avisa dónde.
     */
    @Override
    protected void antesDeEliminar(Residente persona) {
        long id = persona.getId();
        if (registros.tieneCuenta(id)) {
            throw new IllegalStateException("Esta persona tiene una cuenta de usuario y no se puede eliminar. "
                    + "Para quitarle el acceso, desactive su cuenta en Usuarios y accesos.");
        }
        if (registros.tieneVinculos(id)) {
            throw new IllegalStateException("Esta persona figura como propietaria, inquilina o familiar de una unidad. "
                    + "Ponga fecha de fin a sus vínculos (quedan como historial) en lugar de eliminarla.");
        }
        if (registros.esEmpleado(id)) {
            throw new IllegalStateException("Esta persona es empleada del condominio. Márquela como INACTIVO en Empleados.");
        }
        if (registros.tieneMovimientos(id)) {
            throw new IllegalStateException("Esta persona tiene recibos o pagos registrados; se conserva por el historial de cobranza.");
        }
    }

}
