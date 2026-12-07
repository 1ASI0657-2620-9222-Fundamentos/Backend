import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

public final class DemoToken {
    public static void main(String[] args) throws Exception {
        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 bytes.");
        }

        long issuedAt = Instant.now().getEpochSecond();
        String issuer = demoClaim("JWT_ISSUER");
        String audience = demoClaim("JWT_AUDIENCE");
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String claims = encode("""
                {"sub":"organizador-demo","iss":"%s","aud":["%s"],"iat":%d,"exp":%d}
                """.formatted(issuer, audience, issuedAt, issuedAt + 3600));

        String unsigned = header + "." + claims;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] signature = mac.doFinal(unsigned.getBytes(StandardCharsets.US_ASCII));
        System.out.println(unsigned + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature));
    }

    private static String demoClaim(String name) {
        String value = System.getenv(name);
        if (value == null || !value.matches("[A-Za-z0-9-]+")) {
            throw new IllegalStateException(name + " debe contener letras, números o guiones.");
        }
        return value;
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
