package condominio.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Cálculos del módulo financiero (sin acceso a la base de datos, para poder probarlos fácilmente).
 */
public final class CalculoCobros {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private CalculoCobros() {
    }

    /**
     * Reparte un monto en partes proporcionales a los pesos (alícuotas, o 1 para partes iguales).
     * Cada parte se redondea a 2 decimales y la diferencia por redondeo se suma a la parte de mayor peso,
     * así la suma de las partes es siempre exactamente igual al total.
     */
    public static List<BigDecimal> repartir(BigDecimal total, List<BigDecimal> pesos) {
        return repartir(total, pesos, 2);
    }

    /**
     * Alícuotas según el área: cada unidad recibe m² / m² totales × 100, con 4 decimales,
     * y la suma de todas es exactamente 100 %.
     */
    public static List<BigDecimal> alicuotasPorArea(List<BigDecimal> areas) {
        return repartir(CIEN, areas, 4);
    }

    /** Igual que {@link #repartir(BigDecimal, List)} pero con la cantidad de decimales indicada. */
    public static List<BigDecimal> repartir(BigDecimal total, List<BigDecimal> pesos, int decimales) {
        if (pesos.isEmpty()) {
            throw new IllegalArgumentException("No hay entre quiénes repartir");
        }
        BigDecimal sumaPesos = pesos.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sumaPesos.signum() <= 0) {
            throw new IllegalArgumentException("La suma de los pesos debe ser mayor que 0");
        }
        List<BigDecimal> partes = new ArrayList<>();
        BigDecimal asignado = BigDecimal.ZERO;
        int mayor = 0;
        for (int i = 0; i < pesos.size(); i++) {
            BigDecimal parte = total.multiply(pesos.get(i)).divide(sumaPesos, decimales, RoundingMode.HALF_UP);
            partes.add(parte);
            asignado = asignado.add(parte);
            if (pesos.get(i).compareTo(pesos.get(mayor)) > 0) {
                mayor = i;
            }
        }
        BigDecimal diferencia = total.setScale(decimales, RoundingMode.HALF_UP).subtract(asignado);
        BigDecimal ajustada = partes.get(mayor).add(diferencia);
        if (ajustada.signum() >= 0) {
            partes.set(mayor, ajustada);
        } else {
            // Si el ajuste no cabe en una sola parte, descuéntelo sin generar importes negativos.
            BigDecimal porDescontar = diferencia.negate();
            List<Integer> orden = new ArrayList<>();
            for (int i = 0; i < pesos.size(); i++) {
                orden.add(i);
            }
            orden.sort((a, b) -> pesos.get(b).compareTo(pesos.get(a)));
            for (int i : orden) {
                BigDecimal descuento = partes.get(i).min(porDescontar);
                partes.set(i, partes.get(i).subtract(descuento));
                porDescontar = porDescontar.subtract(descuento);
                if (porDescontar.signum() == 0) {
                    break;
                }
            }
        }
        return partes;
    }

    /** Meses (o fracción) de atraso: vence el 15/10 → el 16/10 ya es 1 mes; el 16/11, 2 meses. */
    public static int mesesAtraso(LocalDate vencimiento, LocalDate hoy) {
        if (!hoy.isAfter(vencimiento)) {
            return 0;
        }
        long meses = ChronoUnit.MONTHS.between(vencimiento, hoy);
        if (vencimiento.plusMonths(meses).isBefore(hoy)) {
            meses++;
        }
        return (int) meses;
    }

    /** Mora = subtotal × tasa % × meses de atraso. */
    public static BigDecimal mora(BigDecimal subtotal, BigDecimal tasaMensual, LocalDate vencimiento, LocalDate hoy) {
        int meses = mesesAtraso(vencimiento, hoy);
        if (meses == 0 || tasaMensual == null || tasaMensual.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return subtotal.multiply(tasaMensual).multiply(BigDecimal.valueOf(meses))
                .divide(CIEN, 2, RoundingMode.HALF_UP);
    }

    /** PAGADO si no hay saldo; VENCIDO si pasó la fecha; PARCIAL si hay abonos; si no, PENDIENTE. */
    public static String estadoRecibo(BigDecimal saldo, BigDecimal pagado, LocalDate vencimiento, LocalDate hoy) {
        if (saldo.signum() <= 0) {
            return "PAGADO";
        }
        if (hoy.isAfter(vencimiento)) {
            return "VENCIDO";
        }
        return pagado.signum() > 0 ? "PARCIAL" : "PENDIENTE";
    }
}
