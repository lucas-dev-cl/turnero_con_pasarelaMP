package com.lucasdev.turnero.service.mp;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

/** Respuesta de Mercado Pago al canjear el código de autorización. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MercadoPagoTokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("refresh_token") String refreshToken,
        @JsonProperty("expires_in") Long expiresIn,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("user_id") Long userId
) {
    public Instant calcularExpiracion() {
        return Instant.now().plusSeconds(expiresIn != null ? expiresIn : 21600);
    }
}
