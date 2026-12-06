package com.lucasdev.turnero.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Envia el mail fuera de la request.
 *
 * <p>Motivo: el tiempo de respuesta de un endpoint no puede depender de si hubo
 * que mandar un correo (ni de si el proveedor esta lento o caido). La request
 * encola y sigue; el envio corre en el pool {@code mailExecutor}.</p>
 *
 * <p>Una falla de envio se registra y se descarta: no hay reintentos ni cola
 * persistente todavia (fuera de alcance). Tampoco se loguea el cuerpo, que puede
 * llevar links privados.</p>
 */
@Component
public class EmailDispatcher {

	private static final Logger log = LoggerFactory.getLogger(EmailDispatcher.class);

	private final EmailSender sender;

	public EmailDispatcher(EmailSender sender) {
		this.sender = sender;
	}

	/**
	 * Encola el envio.
	 *
	 * @param message mail ya renderizado
	 */
	@Async("mailExecutor")
	public void dispatch(EmailMessage message) {
		log.info("Iniciando envio de email: to={}, subject={}", message.to(), message.subject());
		try {
			sender.send(message);
			log.info("Mail enviado exitosamente a {} (asunto: {})", message.to(), message.subject());
		} catch (RuntimeException ex) {
			// No se propaga: el cliente ya recibio su respuesta y no debe ver el fallo.
			log.error("No se pudo enviar el mail a {}: {}", message.to(), ex.getMessage(), ex);
		}
	}
}
