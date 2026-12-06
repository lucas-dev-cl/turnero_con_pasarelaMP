package com.lucasdev.turnero.mail;

/**
 * Contrato de envio de mails.
 *
 * <p>Aisla al resto de la aplicacion del proveedor: hoy puede ser SMTP
 * ({@link SmtpEmailSender}) y en dev/test simplemente un log
 * ({@link LogEmailSender}). Cambiar de proveedor (Resend, Brevo, SES, ...) es
 * cambiar la implementacion, no los servicios que arman mails.</p>
 *
 * <p>Se espera que el envio sea rapido y no bloquee la request: lo invoca
 * {@link EmailDispatcher} desde un pool aparte.</p>
 */
public interface EmailSender {

	/**
	 * Envia el mail.
	 *
	 * @param message contenido ya renderizado
	 * @throws RuntimeException si el proveedor falla (lo registra el dispatcher,
	 *                          no se propaga al cliente)
	 */
	void send(EmailMessage message);
}
