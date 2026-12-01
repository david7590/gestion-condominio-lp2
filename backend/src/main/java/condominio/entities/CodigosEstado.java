package condominio.entities;

import jakarta.persistence.AttributeConverter;
import java.util.List;

/** Códigos persistidos de cada catálogo en 05_unidades_y_estados.sql. */
public final class CodigosEstado {
    private CodigosEstado() {}

    public static final List<String> CUENTA = List.of("PENDIENTE", "ACTIVO", "INACTIVO");

    public static byte codigo(List<String> etiquetas, String estado) {
        int indice = etiquetas.indexOf(estado);
        if (indice < 0) throw new IllegalArgumentException("Estado desconocido: " + estado);
        return (byte) (indice + 1);
    }

    public static String etiqueta(List<String> etiquetas, byte codigo) {
        if (codigo < 1 || codigo > etiquetas.size()) throw new IllegalArgumentException("Código de estado desconocido: " + codigo);
        return etiquetas.get(codigo - 1);
    }

    public abstract static class Conversor implements AttributeConverter<String, Byte> {
        private final List<String> etiquetas;

        protected Conversor(String... etiquetas) {
            this.etiquetas = List.of(etiquetas);
        }

        @Override
        public Byte convertToDatabaseColumn(String estado) {
            return estado == null ? null : codigo(etiquetas, estado);
        }

        @Override
        public String convertToEntityAttribute(Byte codigo) {
            return codigo == null ? null : etiqueta(etiquetas, codigo);
        }
    }

    public static final class Unidad extends Conversor {
        public Unidad() { super("DESOCUPADA", "OCUPADA", "EN_REMODELACION"); }
    }

    public static final class Empleado extends Conversor {
        public Empleado() { super("ACTIVO", "INACTIVO"); }
    }

    public static final class AreaComun extends Conversor {
        public AreaComun() { super("ACTIVA", "INACTIVA", "MANTENIMIENTO"); }
    }

    public static final class Periodo extends Conversor {
        public Periodo() { super("ABIERTO", "LIQUIDADO", "CERRADO"); }
    }

    public static final class Recibo extends Conversor {
        public Recibo() { super("PENDIENTE", "PARCIAL", "PAGADO", "VENCIDO", "CANCELADA"); }
    }

    public static final class Pago extends Conversor {
        public Pago() { super("EN_REVISION", "VALIDADO", "RECHAZADO"); }
    }
}
