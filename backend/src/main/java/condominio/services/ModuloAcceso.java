package condominio.services;

import java.util.Arrays;
import java.util.Set;

/**
 * Los módulos del sistema: su página, su API y si admiten cambios.
 * Cada permiso puede aplicar a todos los módulos o solo a una página.
 */
public enum ModuloAcceso {
    CONDOMINIOS(101, "Condominios", "condominio", "condominios", true),
    BLOQUES(102, "Torres y bloques", "bloque", "bloques", true),
    UNIDADES(103, "Unidades", "unidad", "unidades", true),
    PERSONAS(201, "Personas", "persona", "personas", true),
    VINCULOS(202, "Propietarios e inquilinos", "unidad_persona", "unidad-personas", true),
    CATEGORIAS(301, "Categorías de gasto", "categoria_gasto", "categorias-gasto", true),
    PROVEEDORES(302, "Proveedores", "proveedor", "proveedores", true),
    PERIODOS(303, "Periodos de cobro", "periodo", "periodos", true),
    GASTOS(304, "Gastos del mes", "gasto", "gastos", true),
    RECIBOS(305, "Recibos", "recibo", "recibos", true),
    PAGOS(306, "Pagos", "pago", "pagos", true),
    REPORTES(307, "Reportes", "reportes", "reportes", false),
    USUARIOS(401, "Usuarios", "usuario", "acceso/usuarios", true),
    EMPLEADOS(402, "Empleados", "empleado", "empleados", true),
    AREAS(403, "Áreas comunes", "area_comun", "areas-comunes", true),
    INCIDENCIAS(404, "Incidencias", "incidencia", "incidencias", true),
    BITACORA(405, "Bitácora", "bitacora", "bitacora", false),
    CONFIGURACION(406, "Configuración", "configuracion", "configuracion", false);

    private final int id;
    private final String nombre;
    private final String pagina;
    private final String api;
    private final boolean editable;

    ModuloAcceso(int id, String nombre, String pagina, String api, boolean editable) {
        this.id = id;
        this.nombre = nombre;
        this.pagina = pagina;
        this.api = "/api/" + api;
        this.editable = editable;
    }

    public int id() { return id; }
    public String nombre() { return nombre; }
    public String pagina() { return pagina; }
    public boolean editable() { return editable; }

    public static ModuloAcceso paraRuta(String ruta) {
        return Arrays.stream(values())
                .filter(m -> ruta.equals("/" + m.pagina + ".html") || ruta.equals(m.api) || ruta.startsWith(m.api + "/"))
                .findFirst().orElse(null);
    }

    /** accion: LEER, ESCRIBIR o BORRAR. */
    public boolean permite(Set<String> permisos, String accion) {
        if ((this == USUARIOS || this == CONFIGURACION)
                && !permisos.contains("GESTIONAR_ACCESOS")) return false;
        return (permisos.contains(accion) || permisos.contains(accion + ":" + pagina))
                && (editable || "LEER".equals(accion));
    }
}
