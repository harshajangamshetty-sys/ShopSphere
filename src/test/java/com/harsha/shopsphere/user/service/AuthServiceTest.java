package com.harsha.shopsphere.user.service;

import com.harsha.shopsphere.common.security.JwtProperties;
import com.harsha.shopsphere.common.security.JwtService;
import com.harsha.shopsphere.user.dto.LoginRequest;
import com.harsha.shopsphere.user.dto.LoginResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        // JwtProperties is a real record, so the service is built by hand (not @InjectMocks)
        JwtProperties properties = new JwtProperties("x".repeat(44), 30L, "shopsphere-test");
        authService = new AuthService(authenticationManager, jwtService, properties);
    }

    @Test
    void login_success_normalizesEmail_andReturnsBearerToken() {
        Authentication authenticated = UsernamePasswordAuthenticationToken.authenticated(
                "asha@example.com", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authenticated);
        when(jwtService.generateToken(authenticated)).thenReturn("TOKEN");

        LoginResponse response = authService.login(new LoginRequest("  Asha@Example.com ", "password123"));

        ArgumentCaptor<Authentication> sent = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(sent.capture());
        assertEquals("asha@example.com", sent.getValue().getName());
        assertEquals("password123", sent.getValue().getCredentials());

        assertEquals("TOKEN", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(1800L, response.expiresInSeconds());
    }

    @Test
    void login_badCredentials_propagates_andNoTokenIsGenerated() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad"));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("asha@example.com", "wrong")));

        verify(jwtService, never()).generateToken(any());
    }
}