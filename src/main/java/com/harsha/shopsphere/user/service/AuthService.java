package com.harsha.shopsphere.user.service;

import com.harsha.shopsphere.common.security.JwtProperties;
import com.harsha.shopsphere.common.security.JwtService;
import com.harsha.shopsphere.user.dto.LoginRequest;
import com.harsha.shopsphere.user.dto.LoginResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    public AuthService(AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       JwtProperties jwtProperties) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    public LoginResponse login(LoginRequest request) {
        // Same normalisation as registration, so "Asha@X.com" finds "asha@x.com"
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        // 1. An UNAUTHENTICATED token: just "someone claims to be this email with this password"
        // 2. The manager runs the whole chain: load user, check enabled, BCrypt compare.
        //    On any failure it THROWS, so the next line never runs.
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));

        // 3. Verified: build the signed token from the result
        String token = jwtService.generateToken(authentication);

        return new LoginResponse(token, "Bearer", jwtProperties.expirationMinutes() * 60);
    }
}