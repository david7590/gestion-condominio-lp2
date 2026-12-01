package condominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import condominio.services.CalculoCobros;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Prorrateo de gastos, mora y estado del recibo. */
class CalculoCobrosTest {

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    private static BigDecimal suma(List<BigDecimal> l) {
        return l.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void repartePorAlicuota() {
        List<BigDecimal> partes = CalculoCobros.repartir(bd("1000.00"), List.of(bd("50"), bd("30"), bd("20")));
        assertEquals(List.of(bd("500.00"), bd("300.00"), bd("200.00")), partes);
    }

    @Test
    void elRedondeoNoPierdeCentimos() {
        // 100 entre 3 partes iguales = 33.33 + 33.33 + 33.33 = 99.99 → falta 0.01
        List<BigDecimal> partes = CalculoCobros.repartir(bd("100.00"), List.of(bd("1"), bd("1"), bd("1")));
        assertEquals(bd("100.00"), suma(partes));
    }

    @Test
    void elRedondeoVaALaUnidadDeMayorAlicuota() {
        List<BigDecimal> partes = CalculoCobros.repartir(bd("10.00"), List.of(bd("33.3333"), bd("33.3334"), bd("33.3333")));
        assertEquals(bd("10.00"), suma(partes));
        assertEquals(bd("3.34"), partes.get(1));
    }

    @Test
    void ajusteDeUnGastoPequenoNoGeneraImportesNegativos() {
        List<BigDecimal> partes = CalculoCobros.repartir(bd("0.03"),
                List.of(bd("1"), bd("1"), bd("1"), bd("1"), bd("1"), bd("1")));
        assertEquals(List.of(bd("0.00"), bd("0.00"), bd("0.00"), bd("0.01"), bd("0.01"), bd("0.01")), partes);
        assertEquals(bd("0.03"), suma(partes));
    }

    @Test
    void alicuotasSegunAreaSumanCien() {
        // 50, 50 y 100 m² → 25 %, 25 % y 50 %
        assertEquals(List.of(bd("25.0000"), bd("25.0000"), bd("50.0000")),
                CalculoCobros.alicuotasPorArea(List.of(bd("50"), bd("50"), bd("100"))));
        // 3 unidades iguales: 33.3333 + 33.3333 + 33.3334 = 100
        List<BigDecimal> tercios = CalculoCobros.alicuotasPorArea(List.of(bd("70"), bd("70"), bd("70")));
        assertEquals(bd("100.0000"), suma(tercios));
    }

    @Test
    void mesesDeAtraso() {
        LocalDate vence = LocalDate.of(2026, 10, 15);
        assertEquals(0, CalculoCobros.mesesAtraso(vence, LocalDate.of(2026, 10, 15)));
        assertEquals(1, CalculoCobros.mesesAtraso(vence, LocalDate.of(2026, 10, 16)));
        assertEquals(1, CalculoCobros.mesesAtraso(vence, LocalDate.of(2026, 11, 15)));
        assertEquals(2, CalculoCobros.mesesAtraso(vence, LocalDate.of(2026, 11, 16)));
    }

    @Test
    void moraEsSubtotalPorTasaPorMeses() {
        // 500 × 1.5 % × 2 meses = 15.00
        assertEquals(bd("15.00"), CalculoCobros.mora(bd("500.00"), bd("1.50"),
                LocalDate.of(2026, 9, 15), LocalDate.of(2026, 10, 20)));
        assertEquals(bd("0.00"), CalculoCobros.mora(bd("500.00"), bd("1.50"),
                LocalDate.of(2026, 9, 15), LocalDate.of(2026, 9, 10)));
    }

    @Test
    void estadoDelRecibo() {
        LocalDate vence = LocalDate.of(2026, 10, 15);
        LocalDate antes = LocalDate.of(2026, 10, 1);
        LocalDate despues = LocalDate.of(2026, 10, 20);
        assertEquals("PENDIENTE", CalculoCobros.estadoRecibo(bd("100"), bd("0"), vence, antes));
        assertEquals("PARCIAL", CalculoCobros.estadoRecibo(bd("60"), bd("40"), vence, antes));
        assertEquals("VENCIDO", CalculoCobros.estadoRecibo(bd("60"), bd("40"), vence, despues));
        assertEquals("PAGADO", CalculoCobros.estadoRecibo(bd("0"), bd("100"), vence, despues));
    }
}
