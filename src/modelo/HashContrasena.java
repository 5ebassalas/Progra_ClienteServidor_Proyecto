package modelo;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * [ENTREGA FINAL] Protege las contraseñas con PBKDF2, incluido en Java.
 * En la base de datos no se guarda la contraseña, sino el texto "sal:hash" en Base64.
 * La "sal" es un número al azar distinto para cada usuario: así dos personas con la
 * misma contraseña no quedan con el mismo hash.
 */
public final class HashContrasena {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 65536;
    private static final int BITS = 256;

    private HashContrasena() {
        // Solo tiene métodos estáticos: no se crean objetos de esta clase
    }

    /** Devuelve "sal:hash" para guardar una contraseña nueva. */
    public static String generar(String contrasena) {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        Base64.Encoder base64 = Base64.getEncoder();
        return base64.encodeToString(sal) + ":" + base64.encodeToString(calcular(contrasena, sal));
    }

    /** true si la contraseña escrita produce el mismo hash que el guardado. */
    public static boolean verificar(String contrasena, String guardado) {
        if (contrasena == null || guardado == null) {
            return false;
        }
        String[] partes = guardado.split(":");
        if (partes.length != 2) {
            return false;
        }
        try {
            byte[] sal = Base64.getDecoder().decode(partes[0]);
            byte[] esperado = Base64.getDecoder().decode(partes[1]);
            // isEqual compara todos los bytes, sin cortar en el primero distinto
            return MessageDigest.isEqual(esperado, calcular(contrasena, sal));
        } catch (IllegalArgumentException ex) {
            return false;   // el texto guardado no es Base64 válido
        }
    }

    private static byte[] calcular(String contrasena, byte[] sal) {
        PBEKeySpec datos = new PBEKeySpec(contrasena.toCharArray(), sal, ITERACIONES, BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(datos).getEncoded();
        } catch (GeneralSecurityException ex) {
            // El algoritmo viene con Java; si faltara, el programa no puede continuar
            throw new IllegalStateException("No se pudo calcular el hash", ex);
        } finally {
            datos.clearPassword();
        }
    }
}
