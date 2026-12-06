package com.lucasdev.turnero.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import java.io.UnsupportedEncodingException;

/**
 * Envio real por SMTP ({@code spring.mail.*}).
 *
 * <p>Sirve para cualquier proveedor que hable SMTP (Resend, Brevo, Amazon SES,
 * Gmail, ...): solo cambian host, puerto y credenciales por variables de entorno.
 * La direccion remitente es fija ({@code app.mail.from}); el nombre visible puede
 * venir en el {@link EmailMessage} para mostrar el nombre del comercio.</p>
 *
 * <p>El cuerpo va como multipart con la parte de texto y la de HTML, de modo que
 * el cliente de correo elige la que puede mostrar.</p>
 */
public class SmtpEmailSender implements EmailSender {

	private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);

	private final JavaMailSender mailSender;
	private final MailProperties properties;

	public SmtpEmailSender(JavaMailSender mailSender, MailProperties properties) {
		this.mailSender = mailSender;
		this.properties = properties;
	}

	@Override
	public void send(EmailMessage message) {
		log.info("SmtpEmailSender activo (app.mail.enabled=true): enviando a {}", message.to());
		try {
			MimeMessage mime = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(mime, true, "UTF-8");
			String fromName = message.fromName() == null || message.fromName().isBlank()
					? properties.fromName()
					: message.fromName();
			log.debug("Configurando mail: from={}, fromName={}, to={}, subject={}",
					properties.from(), fromName, message.to(), message.subject());
			helper.setFrom(properties.from(), fromName);
			helper.setTo(message.to());
			helper.setSubject(message.subject());
			// (texto, html): genera un multipart/alternative con las dos versiones.
			helper.setText(message.textBody(), message.htmlBody());
			mailSender.send(mime);
			log.info("Mail enviado por SMTP exitosamente a {}", message.to());
		} catch (MessagingException | UnsupportedEncodingException ex) {
			log.error("Error al preparar/enviar mail por SMTP a {}: {}", message.to(), ex.getMessage(), ex);
			throw new IllegalStateException("No se pudo preparar el mail para " + message.to(), ex);
		}
	}
}
