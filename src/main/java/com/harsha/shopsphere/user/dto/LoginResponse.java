package com.harsha.shopsphere.user.dto;

public record LoginResponse(
        String accessToken,
        String tokenType,        // always "Bearer": how the client must send it back
        long expiresInSeconds    // lets React know when to ask the user to log in again
) {
}