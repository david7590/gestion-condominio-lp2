package condominio;

import condominio.entities.Bloque;
import condominio.entities.Departamento;
import condominio.entities.Residente;
import condominio.entities.UnidadPersona;
import condominio.exception.ConflictoNegocioException;
import condominio.repositories.PersonaRepository;
import condominio.repositories.UnidadPersonaRepository;
import condominio.repositories.UnidadRepository;
import condominio.services.OcupacionService;
import condominio.services.UnidadPersonaService;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UnidadPersonaServiceTest {
    private final UnidadPersonaRepository vinculos = mock(UnidadPersonaRepository.class);
    private final UnidadRepository unidades = mock(UnidadRepository.class);
    private final PersonaRepository personas = mock(PersonaRepository.class);
    private final OcupacionService ocupacion = mock(OcupacionService.class);
    private final UnidadPersonaService servicio = new UnidadPersonaService(vinculos, unidades, personas, ocupacion);
    private final UnidadPersona familiar = new UnidadPersona();

    @BeforeEach
    void preparar() {
        var torre = new Bloque();
        torre.setNombre("Torre A");
        var departamento = new Departamento();
        departamento.setId(1L);
        departamento.setBloque(torre);
        departamento.setNumero("101");
        var persona = new Residente();
        persona.setId(7L);
        familiar.setUnidad(departamento);
        familiar.setPersona(persona);
        familiar.setRol("FAMILIAR");
        familiar.setFechaInicio(LocalDate.of(2026, 1, 1));
        familiar.setResponsablePago(true);
        when(unidades.findById(1L)).thenReturn(Optional.of(departamento));
        when(personas.findById(7L)).thenReturn(Optional.of(persona));
        when(vinculos.saveAndFlush(familiar)).thenReturn(familiar);
    }

    @Test
    void familiarPuedeSerElPrimerResponsable() {
        assertTrue(servicio.guardar(familiar).getResponsablePago());
        var orden = inOrder(ocupacion, vinculos);
        orden.verify(ocupacion).bloquearUnidad(1L);
        orden.verify(vinculos).existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNull(1L);
        orden.verify(vinculos).saveAndFlush(familiar);
    }

    @Test
    void otroResponsableDevuelveConflictoConLaIdentidadDeLaUnidad() {
        when(vinculos.existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNull(1L)).thenReturn(true);

        var error = assertThrows(ConflictoNegocioException.class, () -> servicio.guardar(familiar));

        assertEquals("El departamento Torre A - 101 ya cuenta con un responsable de pago registrado", error.getMessage());
        verify(vinculos, never()).saveAndFlush(any());
    }

    @Test
    void convivienteSinResponsabilidadSeGuarda() {
        familiar.setResponsablePago(false);

        assertFalse(servicio.guardar(familiar).getResponsablePago());
        verify(vinculos, never()).existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNull(1L);
    }

    @Test
    void editarElResponsableActualExcluyeSuPropioVinculo() {
        familiar.setId(10L);
        when(vinculos.findById(10L)).thenReturn(Optional.of(familiar));

        assertTrue(servicio.guardar(familiar).getResponsablePago());
        verify(vinculos).existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNullAndIdNot(1L, 10L);
    }

    @Test
    void cerrarVinculoLiberaLaMarcaDeResponsable() {
        familiar.setFechaFin(LocalDate.of(2026, 3, 1));

        assertFalse(servicio.guardar(familiar).getResponsablePago());
        verify(vinculos, never()).existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNull(1L);
    }

    @Test
    void duplicarElMismoRolVigenteTamBienEsConflicto() {
        familiar.setResponsablePago(false);
        when(vinculos.existeVigente(1L, 7L, "FAMILIAR", null)).thenReturn(true);

        assertThrows(ConflictoNegocioException.class, () -> servicio.guardar(familiar));
        verify(vinculos, never()).saveAndFlush(any());
    }
}
