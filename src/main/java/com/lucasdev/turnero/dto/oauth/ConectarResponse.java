package com.lucasdev.turnero.dto.oauth;

/**
 * Respuesta de "conectar".
 *
 * @param authorizationUrl URL de Mercado Pago a la que se redirige al dueño
 */
public record ConectarResponse(String authorizationUrl) {
}
