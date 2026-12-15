package com.harsha.shopsphere.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;


import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.util.Base64;

@Configuration
public class JwtConfig {

    @Bean
    public SecretKey jwtSecretKey(JwtProperties jwtProperties) {

        byte[] decodedKey;
        try {
            decodedKey = Base64.getDecoder().decode(jwtProperties.secret());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("JWT secret must be valid Base64", e);
        }

        if (decodedKey.length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes");
        }

        return new SecretKeySpec(decodedKey, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey secretKey){

        return NimbusJwtEncoder
                .withSecretKey(secretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey secretKey , JwtProperties jwtProperties) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                                                .withSecretKey(secretKey)
                                                .macAlgorithm(MacAlgorithm.HS256)
                                                .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(
                        jwtProperties.issuer()
                )
        );

        return decoder;
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
