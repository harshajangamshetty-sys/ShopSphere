package com.harsha.shopsphere.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String ISSUER = "shopsphere-test";
    private static final String SECRET = secretOf("unit-test-secret-key-0123456789-abcdefghij");
    private static final String OTHER_SECRET = secretOf("another-secret-key-9876543210-zyxwvutsrq");

    private final JwtConfig config = new JwtConfig();

    // The decoder checks expiry against the REAL clock, so "now" must be real time.
    private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    private static String secretOf(String raw) {
        return Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    private JwtProperties properties(String secret, String issuer) {
        return new JwtProperties(secret, 30L, issuer);
    }

    private JwtService serviceFor(String secret, String issuer, Instant issuedAt) {
        JwtProperties props = properties(secret, issuer);
        JwtEncoder encoder = config.jwtEncoder(config.jwtSecretKey(props));
        return new JwtService(encoder, props, Clock.fixed(issuedAt, ZoneOffset.UTC));
    }

    private JwtDecoder decoder() {
        JwtProperties props = properties(SECRET, ISSUER);
        return config.jwtDecoder(config.jwtSecretKey(props), props);
    }

    private Authentication customerAuthentication() {
        return UsernamePasswordAuthenticationToken.authenticated(
                "asha@example.com", null,
                List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
    }

    @Test
    void generatedToken_decodesToSubjectIssuerAndAuthorities() {
        String token = serviceFor(SECRET, ISSUER, now).generateToken(customerAuthentication());

        Jwt jwt = decoder().decode(token);

        assertEquals("asha@example.com", jwt.getSubject());
        assertEquals(ISSUER, jwt.getClaimAsString("iss"));
        assertEquals(List.of("ROLE_CUSTOMER"), jwt.getClaimAsStringList("authorities"));
    }

    @Test
    void generatedToken_expiresExactlyAfterConfiguredMinutes() {
        String token = serviceFor(SECRET, ISSUER, now).generateToken(customerAuthentication());

        Jwt jwt = decoder().decode(token);

        assertEquals(now, jwt.getIssuedAt());
        assertEquals(now.plus(30, ChronoUnit.MINUTES), jwt.getExpiresAt());
    }

    @Test
    void expiredToken_isRejected() {
        Instant twoHoursAgo = now.minus(2, ChronoUnit.HOURS);
        String token = serviceFor(SECRET, ISSUER, twoHoursAgo).generateToken(customerAuthentication());

        assertThrows(JwtException.class, () -> decoder().decode(token));
    }

    @Test
    void tamperedToken_isRejected() {
        String token = serviceFor(SECRET, ISSUER, now).generateToken(customerAuthentication());
        String[] parts = token.split("\\.");
        char original = parts[2].charAt(5);
        char replacement = original == 'A' ? 'B' : 'A';
        String tampered = parts[0] + "." + parts[1] + "."
                + parts[2].substring(0, 5) + replacement + parts[2].substring(6);

        assertThrows(JwtException.class, () -> decoder().decode(tampered));
    }

    @Test
    void tokenSignedWithDifferentSecret_isRejected() {
        String token = serviceFor(OTHER_SECRET, ISSUER, now).generateToken(customerAuthentication());

        assertThrows(JwtException.class, () -> decoder().decode(token));
    }

    @Test
    void tokenWithWrongIssuer_isRejected() {
        String token = serviceFor(SECRET, "someone-else", now).generateToken(customerAuthentication());

        assertThrows(JwtException.class, () -> decoder().decode(token));
    }

    @Test
    void garbageToken_isRejected() {
        assertThrows(JwtException.class, () -> decoder().decode("not-a-jwt"));
    }
}