package com.lucasdev.turnero.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(
        @NotBlank(message = "Email es requerido")
        @Email(message = "Email inválido")
        String email,
        
        @NotBlank(message = "Refresh token es requerido")
        String refreshToken
) {
}