package com.harsha.shopsphere.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    public JwtService(JwtEncoder jwtEncoder , JwtProperties jwtProperties , Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
        this.clock = clock;
    }

    public String generateToken(Authentication authentication) {

        Instant now = Instant.now(clock);

        List<String> authorities =
                authentication.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList();

        JwtClaimsSet claims =
                JwtClaimsSet
                        .builder()
                        .issuer(jwtProperties.issuer())
                        .issuedAt(now)
                        .expiresAt(now.plus(jwtProperties.expirationMinutes() , ChronoUnit.MINUTES))
                        .subject(authentication.getName())
                        .claim("authorities" , authorities)
                        .build();

        return jwtEncoder
                .encode(JwtEncoderParameters
                        .from(claims))
                .getTokenValue();
    }

}
