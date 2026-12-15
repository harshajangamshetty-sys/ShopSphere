package com.harsha.shopsphere.common.security;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtConfigTest {

    private final JwtConfig config = new JwtConfig();

    private JwtProperties withSecret(String secret) {
        return new JwtProperties(secret, 30L, "shopsphere-test");
    }

    private String base64Of(String raw) {
        return Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void validSecret_buildsHmacSha256Key() {
        String secret = base64Of("unit-test-secret-key-0123456789-abcdefghij");

        SecretKey key = config.jwtSecretKey(withSecret(secret));

        assertEquals("HmacSHA256", key.getAlgorithm());
        assertEquals(42, key.getEncoded().length);
    }

    @Test
    void secretShorterThan32Bytes_isRejected() {
        String shortSecret = base64Of("too-short-secret");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> config.jwtSecretKey(withSecret(shortSecret)));

        assertTrue(ex.getMessage().contains("32 bytes"));
    }

    @Test
    void secretThatIsNotBase64_isRejected_withTheRealCause() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> config.jwtSecretKey(withSecret("not valid base64 !!!")));

        assertTrue(ex.getMessage().contains("Base64"));
        assertInstanceOf(IllegalArgumentException.class, ex.getCause());
    }
}