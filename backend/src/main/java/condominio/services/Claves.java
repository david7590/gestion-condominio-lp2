package condominio.services;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Claves {
    private static final SecureRandom AZAR = new SecureRandom();
    private static final int ITERACIONES = 600_000;

    private Claves() {}

    public static String token() {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(azar(32));
    }

    public static String guardar(String clave) {
        byte[] sal = azar(16);
        return Base64.getEncoder().encodeToString(sal) + ":" +
                Base64.getEncoder().encodeToString(derivar(clave, sal));
    }

    public static boolean coincide(String clave, String guardada) {
        String[] partes = guardada.split(":", 2);
        return MessageDigest.isEqual(Base64.getDecoder().decode(partes[1]),
                derivar(clave, Base64.getDecoder().decode(partes[0])));
    }

    public static boolean igual(String a, String b) {
        return a != null && b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] azar(int cantidad) {
        byte[] bytes = new byte[cantidad];
        AZAR.nextBytes(bytes);
        return bytes;
    }

    private static byte[] derivar(String clave, byte[] sal) {
        var especificacion = new PBEKeySpec(clave.toCharArray(), sal, ITERACIONES, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacion).getEncoded();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("No se pudo procesar la contraseña", error);
        } finally {
            especificacion.clearPassword();
        }
    }
}
