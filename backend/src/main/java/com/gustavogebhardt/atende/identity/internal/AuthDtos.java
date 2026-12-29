package com.gustavogebhardt.atende.identity.internal;

import com.gustavogebhardt.atende.identity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 1, max = 120) String password
    ) {
    }

    public record LoginResponse(String token, UserResponse user) {
    }

    public record UserResponse(UUID id, String email, String displayName, Role role) {
    }
}
