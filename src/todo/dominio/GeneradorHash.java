package todo.dominio;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;


public final class GeneradorHash {

    private static final int ITERACIONES = 65_536;
    private static final int BITS_HASH = 256;
    private static final int BYTES_SAL = 16;
    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";

    private GeneradorHash() {
    }

    public static String generar(String contrasena) {
        if (contrasena == null) {
            throw new IllegalArgumentException("La contraseña no puede ser nula.");
        }
        byte[] sal = new byte[BYTES_SAL];
        new SecureRandom().nextBytes(sal);
        byte[] hash = derivar(contrasena, sal);
        return Base64.getEncoder().encodeToString(sal) + ":"
                + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verificar(String contrasena, String credencial) {
        if (contrasena == null || credencial == null) {
            return false;
        }
        String[] partes = credencial.split(":", -1);
        if (partes.length != 2 || partes[0].isEmpty() || partes[1].isEmpty()) {
            return false;
        }
        try {
            byte[] sal = Base64.getDecoder().decode(partes[0]);
            byte[] esperado = Base64.getDecoder().decode(partes[1]);
            return MessageDigest.isEqual(esperado, derivar(contrasena, sal));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derivar(String contrasena, byte[] sal) {
        PBEKeySpec spec = new PBEKeySpec(contrasena.toCharArray(), sal, ITERACIONES, BITS_HASH);
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo calcular el hash", e);
        } finally {
            spec.clearPassword();
        }
    }
}
