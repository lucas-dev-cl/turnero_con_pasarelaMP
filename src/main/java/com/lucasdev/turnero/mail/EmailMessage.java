package com.lucasdev.turnero.mail;

/**
 * Un mail listo para enviar: destinatario, asunto y cuerpo en HTML y en texto.
 *
 * <p>Es un objeto de datos puro, sin dependencias del proveedor: lo arma quien
 * conoce el negocio (por ejemplo el mail "Tus turnos") y lo consume un
 * {@link EmailSender}. La version de texto plano no es opcional: es el respaldo
 * para clientes de correo que no renderizan HTML.</p>
 *
 * @param to       direccion del destinatario
 * @param subject  asunto visible
 * @param htmlBody cuerpo HTML ya renderizado
 * @param textBody mismo contenido en texto plano
 * @param fromName nombre visible del remitente (si es null se usa el configurado;
 *                 permite mostrar el nombre del comercio)
 */
public record EmailMessage(String to, String subject, String htmlBody, String textBody, String fromName) {

	/** Mail que usa el nombre de remitente configurado en {@code app.mail.from-name}. */
	public EmailMessage(String to, String subject, String htmlBody, String textBody) {
		this(to, subject, htmlBody, textBody, null);
	}
}
