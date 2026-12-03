package com.lucasdev.turnero.integration.mercadoPago.request;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Propiedades {@code mp.*} de application.yml.
 *
 * @param baseUrl       URL de la API
 * @param usarTokenLocal true usa accessToken; false usa OAuth
 * @param accessToken   token para pruebas o un solo dueño
 * @param publicKey     Public Key de la app (la usa el front)
 * @param webhookSecret clave secreta de la sección Webhooks
 * @param successUrl    retorno si el pago sale bien
 * @param failureUrl    retorno si falla
 * @param pendingUrl    retorno si queda pendiente
 */
@ConfigurationProperties(prefix = "mp") // Recibe lo que sea que empiece con "mp" definido en el properties, de esa forma establecemos el valor de la variable de entorno al atributo access-token
public record MercadoPagoProperties(
        String baseUrl,
        @DefaultValue("true") boolean usarTokenLocal,
        String accessToken,
        String publicKey,
        String webhookSecret,
        String successUrl,
        String failureUrl,
        String pendingUrl) {
}
