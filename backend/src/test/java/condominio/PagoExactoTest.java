package condominio;

import condominio.entities.Cuota;
import condominio.entities.Departamento;
import condominio.entities.Pago;
import condominio.repositories.PagoRepository;
import condominio.repositories.PersonaRepository;
import condominio.repositories.ReciboRepository;
import condominio.services.MorosidadService;
import condominio.services.PagoService;
import condominio.services.ReciboService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PagoExactoTest {
    private final PagoRepository pagos = mock(PagoRepository.class);
    private final ReciboRepository recibos = mock(ReciboRepository.class);
    private final ReciboService cobros = mock(ReciboService.class);
    private final MorosidadService morosidad = mock(MorosidadService.class);
    private final PagoService servicio = new PagoService(
            pagos, recibos, mock(PersonaRepository.class), cobros, morosidad, "comprobantes-prueba");
    private final Cuota cuota = new Cuota();
    private final LocalDateTime fecha = LocalDateTime.of(2026, 10, 15, 12, 0);

    @BeforeEach
    void preparar() {
        var departamento = new Departamento();
        departamento.setId(3L);
        cuota.setId(5L);
        cuota.setUnidad(departamento);
        cuota.setTotal(new BigDecimal("100.00"));
        when(recibos.findLockedById(5L)).thenReturn(Optional.of(cuota));
    }

    @Test
    void pagoExactoAceptaRepresentacionesDecimalesEquivalentes() {
        var solicitud = pago("100");
        when(pagos.suma(5L, "EN_REVISION", null)).thenReturn(BigDecimal.ZERO);
        when(pagos.saveAndFlush(solicitud)).thenReturn(solicitud);

        var resultado = servicio.guardar(solicitud);

        assertEquals("VALIDADO", resultado.getEstado());
        assertEquals(fecha.toLocalDate(), cuota.getFechaPago());
        verify(cobros, times(2)).recalcular(cuota);
        verify(morosidad).actualizar(3L);
    }

    @Test
    void montoInexactoNoRegistraPago() {
        when(pagos.suma(5L, "EN_REVISION", null)).thenReturn(BigDecimal.ZERO);

        assertThrows(IllegalArgumentException.class, () -> servicio.guardar(pago("99.99")));

        verify(pagos, never()).saveAndFlush(any());
        verifyNoInteractions(morosidad);
    }

    @Test
    void cuotaCanceladaODuplicadaNoAdmitePago() {
        for (String estado : new String[]{"CANCELADA", "PAGADO"}) {
            cuota.setEstado(estado);
            assertThrows(IllegalStateException.class, () -> servicio.guardar(pago("100.00")));
        }
        verifyNoInteractions(pagos, cobros, morosidad);
    }

    private Pago pago(String importe) {
        var pago = new Pago();
        pago.setRecibo(cuota);
        pago.setMonto(new BigDecimal(importe));
        pago.setFechaPago(fecha);
        pago.setMetodoPago("EFECTIVO");
        return pago;
    }
}
