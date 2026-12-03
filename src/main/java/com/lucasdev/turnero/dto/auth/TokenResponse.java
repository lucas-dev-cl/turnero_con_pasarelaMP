package com.lucasdev.turnero.dto.auth;

public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {
}
