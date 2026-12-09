package com.harsha.shopsphere.common.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtUserAuthenticationConverterTest {

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private JwtUserAuthenticationConverter converter;

    private Jwt jwtFor(String subject) {
        return Jwt.withTokenValue("token").header("alg", "HS256").subject(subject).build();
    }

    @Test
    void existingEnabledUser_becomesAuthenticatedWithFreshAuthorities() {
        UserDetails user = org.springframework.security.core.userdetails.User
                .withUsername("asha@example.com").password("hash").authorities("ROLE_SELLER").build();
        when(userDetailsService.loadUserByUsername("asha@example.com")).thenReturn(user);

        AbstractAuthenticationToken result = converter.convert(jwtFor("asha@example.com"));

        assertTrue(result.isAuthenticated());
        assertEquals("asha@example.com", result.getName());
        assertTrue(result.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SELLER")));
    }

    @Test
    void unknownUser_isRejectedAsInvalidToken() {
        when(userDetailsService.loadUserByUsername("ghost@example.com"))
                .thenThrow(new UsernameNotFoundException("missing"));

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(jwtFor("ghost@example.com")));
    }

    @Test
    void disabledUser_isRejectedAsInvalidToken() {
        UserDetails disabled = org.springframework.security.core.userdetails.User
                .withUsername("asha@example.com").password("hash").authorities("ROLE_CUSTOMER")
                .disabled(true).build();
        when(userDetailsService.loadUserByUsername("asha@example.com")).thenReturn(disabled);

        assertThrows(InvalidBearerTokenException.class,
                () -> converter.convert(jwtFor("asha@example.com")));
    }
}