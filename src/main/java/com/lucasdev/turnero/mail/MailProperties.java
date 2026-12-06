package com.lucasdev.turnero.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Propiedades {@code app.mail.*} de application.properties.
 *
 * @param enabled         true envia por SMTP; false (default) solo loguea, sin
 *                        credenciales ni proveedor configurado
 * @param from            direccion remitente fija de la aplicacion
 * @param fromName        nombre visible por defecto (los mails del comercio
 *                        mandan el nombre del comercio en el mensaje)
 * @param frontendBaseUrl origen publico del front, para armar los links de los
 *                        mails (ej. {@code https://turnero.app})
 */
@ConfigurationProperties("app.mail")
public record MailProperties(
		@DefaultValue("false") boolean enabled,
		@DefaultValue("no-reply@turnero.local") String from,
		@DefaultValue("Turnero") String fromName,
		@DefaultValue("http://localhost:5173") String frontendBaseUrl) {
}
