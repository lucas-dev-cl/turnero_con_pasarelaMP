package com.lucasdev.turnero.dto.pago;

/**
 * Respuesta para el front.
 *
 * @param checkoutUrl URL a la que hay que redirigir al cliente
 */
public record IniciarPagoResponse(String checkoutUrl) {
}
