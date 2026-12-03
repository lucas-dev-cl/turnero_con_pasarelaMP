package com.lucasdev.turnero.dto.pago;

/**
 * Order recién creada en la pasarela.
 *
 * @param orderId     id de la order
 * @param checkoutUrl URL de pago
 */
public record OrderCreada(String orderId, String checkoutUrl) {
}
