package com.lucasdev.turnero.service.myappointments;

/**
 * Limite de intentos por clave (IP o telefono) para las acciones publicas que
 * mandan mails.
 *
 * <p>Es una interfaz para poder cambiar la implementacion (memoria, Redis,
 * Bucket4j) sin tocar los servicios. La implementacion actual es
 * {@link InMemoryRequestRateLimiter}.</p>
 */
public interface RequestRateLimiter {

	/**
	 * Registra un intento para la clave.
	 *
	 * @param clave identificador del consumidor (ej. {@code ip:190.1.2.3})
	 * @return {@code true} si el intento entra en la ventana; {@code false} si se
	 *         supero el limite y hay que responder 429
	 */
	boolean tryConsume(String clave);
}
