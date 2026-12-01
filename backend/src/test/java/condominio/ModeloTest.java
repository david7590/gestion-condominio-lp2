package condominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import condominio.entities.*;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** El modelo debe coincidir con las 14 tablas de database/01_estructura.sql. */
class ModeloTest {

    private static final List<Class<?>> ENTIDADES = List.of(
            Condominio.class, Bloque.class, Departamento.class,                       // estructura
            Residente.class, UnidadPersona.class,                                 // personas y roles
            CategoriaGasto.class, Proveedor.class, Periodo.class, Gasto.class,  // financiero
            Cuota.class, ReciboDetalle.class, Pago.class,
            Empleado.class, AreaComun.class);                                   // operación

    @Test
    void hayCatorceEntidadesConLasTablasDelScript() {
        Set<String> tablas = ENTIDADES.stream().peek(c -> assertTrue(c.isAnnotationPresent(Entity.class)))
                .map(c -> c.getAnnotation(Table.class).name()).collect(Collectors.toSet());
        assertEquals(Set.of("condominio", "bloque", "unidad", "persona", "unidad_persona", "categoria_gasto",
                "proveedor", "periodo", "gasto", "recibo", "recibo_detalle", "pago", "empleado", "area_comun"), tablas);
    }
}
