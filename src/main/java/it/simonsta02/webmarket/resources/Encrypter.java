package it.simonsta02.webmarket.resources;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Password hashing based on PBKDF2-HMAC-SHA256 with a random per-user
 * salt. The stored format is:
 *
 * <pre>pbkdf2_sha256$&lt;iterations&gt;$&lt;base64 salt&gt;$&lt;base64 hash&gt;</pre>
 *
 * Hashes produced by the first release of the application (PBKDF2-SHA1
 * with a single fixed salt, plain base64 without prefix) are still
 * accepted and transparently upgraded at the next successful login.
 *
 * @author sims
 */
public final class Encrypter {

    private static final String PREFIX = "pbkdf2_sha256";
    private static final int ITERATIONS = 210_000;
    private static final int KEY_BITS = 256;
    private static final int SALT_BYTES = 16;

    private static final byte[] LEGACY_SALT = {
        -70, 6, -111, 113, -13, -42, -100, 11, -17, -10, -26, -6, 14, -16, 76, 94
    };

    private static final Encrypter INSTANCE = new Encrypter();

    private final SecureRandom random = new SecureRandom();

    private Encrypter() {
    }

    public static Encrypter getInstance() {
        return INSTANCE;
    }

    public String hashPassword(String password) {
        if (password == null) {
            throw new IllegalArgumentException("password must not be null");
        }
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        byte[] hash = pbkdf2(password, salt, ITERATIONS, KEY_BITS, "PBKDF2WithHmacSHA256");
        Base64.Encoder encoder = Base64.getEncoder();
        return PREFIX + "$" + ITERATIONS + "$" + encoder.encodeToString(salt)
                + "$" + encoder.encodeToString(hash);
    }

    /**
     * @return true when the given password matches the stored hash, either
     *         in the current or in the legacy format.
     */
    public boolean verifyPassword(String password, String stored) {
        if (password == null || stored == null || stored.isEmpty()) {
            return false;
        }
        if (stored.startsWith(PREFIX + "$")) {
            String[] parts = stored.split("\\$");
            if (parts.length != 4) {
                return false;
            }
            try {
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);
                byte[] actual = pbkdf2(password, salt, iterations, expected.length * 8,
                        "PBKDF2WithHmacSHA256");
                return MessageDigest.isEqual(expected, actual);
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
        if (!stored.contains("$")) { // legacy v1 hash
            try {
                byte[] expected = Base64.getDecoder().decode(stored);
                byte[] actual = pbkdf2(password, LEGACY_SALT, 65_536, 128,
                        "PBKDF2WithHmacSHA1");
                return MessageDigest.isEqual(expected, actual);
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
        return false;
    }

    /**
     * True when the stored hash should be replaced after a successful login.
     */
    public boolean needsUpgrade(String stored) {
        return stored != null && !stored.startsWith(PREFIX + "$");
    }

    /**
     * The placeholder stored in the database for the administrator account
     * before the first password change.
     */
    public static boolean isBootstrapHash(String stored) {
        return "!bootstrap".equals(stored);
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterations,
            int keyBits, String algorithm) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, keyBits);
            return SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("PBKDF2 not available", ex);
        }
    }
}
