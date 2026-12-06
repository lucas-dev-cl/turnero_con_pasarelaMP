package com.lucasdev.turnero.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Implementacion de desarrollo: registra el mail y no lo envia.
 *
 * <p>Es la que se activa con {@code app.mail.enabled=false} (default en dev y
 * test), asi los flujos que mandan correos se pueden ejercitar sin credenciales
 * de un proveedor. Solo loguea destinatario, asunto y tamanio: el cuerpo puede
 * contener links privados ({@code manage_token}) y no debe quedar en los logs.</p>
 */
public class LogEmailSender implements EmailSender {

	private static final Logger log = LoggerFactory.getLogger(LogEmailSender.class);

	@Override
	public void send(EmailMessage message) {
		log.info("LogEmailSender activo (app.mail.enabled=false): to={} subject={} htmlChars={} textChars={}",
				message.to(), message.subject(), message.htmlBody().length(), message.textBody().length());
	}
}
