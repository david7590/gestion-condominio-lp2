package condominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import condominio.entities.*;
import condominio.repositories.*;
import condominio.services.PeriodoService;
import condominio.services.ReciboService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class VistaPreviaLiquidacionTest {

    @Test
    void simulaSinEmitirYLaEmisionConservaLosImportes() {
        var periodos = mock(PeriodoRepository.class);
        var gastos = mock(GastoRepository.class);
        var unidades = mock(UnidadRepository.class);
        var vinculos = mock(UnidadPersonaRepository.class);
        var recibos = mock(ReciboRepository.class);
        var detalles = mock(ReciboDetalleRepository.class);
        var servicio = new PeriodoService(periodos, mock(CondominioRepository.class), gastos, unidades,
                vinculos, recibos, detalles, mock(PagoRepository.class), mock(ReciboService.class), mock(condominio.services.MorosidadService.class));

        var condominio = new Condominio();
        condominio.setId(1L);
        var periodo = new Periodo();
        periodo.setId(2L);
        periodo.setCondominio(condominio);
        periodo.setAnio(2026);
        periodo.setMes(11);
        periodo.setEstado("ABIERTO");
        periodo.setMetodoReparto("ALICUOTA");
        var unidadA = new Departamento();
        unidadA.setId(3L);
        unidadA.setAlicuota(new BigDecimal("2.5"));
        var unidadB = new Departamento();
        unidadB.setId(4L);
        unidadB.setAlicuota(new BigDecimal("97.5"));
        var categoria = new CategoriaGasto();
        categoria.setId(5L);
        categoria.setNombre("Limpieza");
        var gasto = new Gasto();
        gasto.setCategoria(categoria);
        gasto.setMonto(new BigDecimal("1200.00"));

        when(periodos.findById(2L)).thenReturn(Optional.of(periodo));
        when(periodos.bloquear(2L)).thenReturn(Optional.of(periodo));
        when(gastos.findByPeriodoId(2L)).thenReturn(List.of(gasto));
        when(unidades.deCondominio(1L)).thenReturn(List.of(unidadA, unidadB));
        when(recibos.save(any(Cuota.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        var previa = servicio.vistaPrevia(2L);
        assertEquals(new BigDecimal("1200.00"), previa.total());
        assertEquals(new BigDecimal("30.00"), previa.cuotas().get(0).subtotal());
        assertEquals(new BigDecimal("30.00"), previa.cuotas().get(0).conceptos().get(0).monto());
        assertEquals("ABIERTO", periodo.getEstado());
        verifyNoInteractions(recibos, detalles);

        unidadB.setAlicuota(new BigDecimal("97.4"));
        assertThrows(IllegalStateException.class, () -> servicio.vistaPrevia(2L));
        unidadB.setAlicuota(new BigDecimal("97.5"));

        servicio.liquidar(2L);
        var captor = ArgumentCaptor.forClass(Cuota.class);
        verify(recibos, org.mockito.Mockito.times(2)).save(captor.capture());
        assertEquals(previa.cuotas().stream().map(PeriodoService.CuotaReparto::subtotal).toList(),
                captor.getAllValues().stream().map(Cuota::getSubtotal).toList());
    }
}
