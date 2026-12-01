package condominio.entities;

/**
 * Formatos que se validan en las entidades (@Pattern). Son los mismos que valida el navegador
 * (REGLAS en static/js/comun/utilidades.js), así que el servidor rechaza lo mismo aunque
 * alguien llame a la API directamente.
 */
public final class Reglas {

    private static final String LETRAS = "A-Za-zÁÉÍÓÚÜÑáéíóúüñ";

    /** Documentos peruanos. */
    public static final String RUC = "^(10|15|17|20)\\d{9}$";

    /** Solo números, de 7 a 9 dígitos (fijo o celular). */
    public static final String TELEFONO = "^\\d{7,9}$";
    /** Nombres de personas, cargos, distritos: solo letras, espacios, punto, guion y apóstrofo. */
    public static final String NOMBRE = "^[" + LETRAS + "][" + LETRAS + "' .-]*[" + LETRAS + ".]$";
    /** Textos libres (razón social, dirección, descripciones): letras, números y signos comunes. */
    public static final String TEXTO = "^[" + LETRAS + "0-9][" + LETRAS + "0-9 .,&'()/°ºª#-]*$";
    /** Número de unidad: 101, E-12, D-03. */
    public static final String CODIGO = "^[A-Z0-9][A-Z0-9-]{0,9}$";
    /** Comprobante electrónico: serie-número, F001-000123. */
    public static final String FACTURA = "^[A-Z0-9]{1,4}-\\d{1,8}$";
    /** N.º de operación bancaria o Yape. */
    public static final String OPERACION = "^[A-Z0-9-]{4,30}$";
    /** N.º de cuenta bancaria: números y guiones. */
    public static final String CUENTA = "^\\d[\\d-]{8,28}\\d$";
    public static final String CORREO = "^[^\\s@]+@[^\\s@]+\\.[A-Za-z]{2,}$";

    public static final String MSG_RUC = "RUC: 11 números que empiezan con 10, 15, 17 o 20";
    public static final String MSG_TELEFONO = "Teléfono: solo números, de 7 a 9 dígitos";
    public static final String MSG_NOMBRE = "solo letras y espacios";
    public static final String MSG_TEXTO = "use letras, números y signos comunes (. , - & /)";
    public static final String MSG_CORREO = "Correo no válido, ej.: nombre@correo.com";

    private Reglas() {
    }
}
