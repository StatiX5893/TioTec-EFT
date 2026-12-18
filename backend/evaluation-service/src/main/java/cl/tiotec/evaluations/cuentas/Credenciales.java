package cl.tiotec.evaluations.cuentas;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Las contraseñas y los códigos nunca se guardan en texto visible.
final class Credenciales {
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int ITERACIONES = 600_000;

    private Credenciales() { }

    static String secreto() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String huella(String secreto) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(secreto.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static String clave(String password) {
        byte[] sal = new byte[16];
        ALEATORIO.nextBytes(sal);
        return HexFormat.of().formatHex(sal) + ":" + HexFormat.of().formatHex(derivar(password, sal));
    }

    static boolean coincide(String password, String guardada) {
        String[] partes = guardada.split(":", 2);
        byte[] sal = HexFormat.of().parseHex(partes[0]);
        return MessageDigest.isEqual(HexFormat.of().parseHex(partes[1]), derivar(password, sal));
    }

    private static byte[] derivar(String password, byte[] sal) {
        PBEKeySpec datos = new PBEKeySpec(password.toCharArray(), sal, ITERACIONES, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(datos).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            datos.clearPassword();
        }
    }
}
