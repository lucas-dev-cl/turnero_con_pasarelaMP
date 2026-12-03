package com.lucasdev.turnero.integration.mercadoPago.request;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "mp.oauth")
public record MercadoPagoOAuthProperties(
        String clientId,
        String clientSecret,
        String redirectUri,
        String authorizationUrl,
        String frontUrl,
        String encryptionKey,
        @DefaultValue("false") boolean testToken) {
}
