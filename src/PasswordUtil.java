import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;

/** SHA-256 password hashing. Raw passwords are never saved. */
public class PasswordUtil {
    public static String hashPassword(String password) {
        try {
            // 1. Initialize SHA-256 hashing algorithm
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            // 2. Convert the password string into a byte array and hash it
            byte[] encodedHash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            // 3. Convert the raw bytes into a readable hexadecimal string
            StringBuilder hexString = new StringBuilder();
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }
}
