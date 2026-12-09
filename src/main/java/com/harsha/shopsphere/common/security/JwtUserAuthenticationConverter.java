package com.harsha.shopsphere.common.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

// Runs AFTER the JwtDecoder has accepted the token (signature, expiry, issuer are fine).
// Its job: turn the verified token into "the current user".
@Component
public class JwtUserAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    // Spring's INTERFACE, not CustomUserDetailsService: common must never import the user module.
    private final UserDetailsService userDetailsService;

    public JwtUserAuthenticationConverter(UserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UserDetails user;
        try {
            // The subject of our token is the email. Reload the user from the DATABASE,
            // so a role change or a ban applies on the very next request.
            user = userDetailsService.loadUserByUsername(jwt.getSubject());
        } catch (UsernameNotFoundException e) {
            throw new InvalidBearerTokenException("Token does not belong to an existing user", e);
        }

        if (!user.isEnabled()) {
            throw new InvalidBearerTokenException("User account is disabled");
        }

        // principal = the full UserDetails (so controllers can read the id and role),
        // credentials = null (never keep a password or token here),
        // authorities = freshly loaded from the DB, e.g. ROLE_ADMIN.
        return UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
    }
}