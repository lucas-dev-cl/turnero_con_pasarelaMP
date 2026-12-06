package com.lucasdev.turnero.mail;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.comercio.Comercio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Arma el mail "Tus proximos turnos en {comercio}".
 *
 * <p>Responsabilidad unica: pasar los turnos del cliente a un modelo presentable
 * (fechas en la zona del comercio, un link de gestion por turno) y renderizarlo
 * con las plantillas {@code mis-turnos.html} / {@code mis-turnos.txt}.</p>
 *
 * <p>El {@code manage_token} aparece solo dentro de esos links: es la llave del
 * cliente y no debe mostrarse ni loguearse en otro lugar.</p>
 */
@Component
public class MisTurnosMailer {

	private static final String PLANTILLA = "mis-turnos";
	private static final Locale LOCALE = Locale.forLanguageTag("es-AR");
	// "Lunes 10 de febrero": el nombre del dia y del mes se formatean en es-AR.
	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", LOCALE);
	private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm", LOCALE);

	private final EmailTemplateRenderer renderer;
	private final MailProperties properties;
	private final ZoneId zone;

	public MisTurnosMailer(EmailTemplateRenderer renderer, MailProperties properties,
			@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone) {
		this.renderer = renderer;
		this.properties = properties;
		this.zone = ZoneId.of(timeZone);
	}

	/**
	 * Construye el mensaje completo (asunto, HTML y texto).
	 *
	 * @param comercio      comercio dueño de los turnos (aporta el nombre y el slug del link)
	 * @param destinatario  email del turno ({@code contact_email}), ya normalizado
	 * @param nombreCliente nombre del cliente para el saludo
	 * @param turnos        turnos futuros, ya ordenados por fecha
	 * @return mail listo para encolar
	 */
	public EmailMessage armar(Comercio comercio, String destinatario, String nombreCliente,
			List<Appointment> turnos) {
		MisTurnosMailModel modelo = construirModelo(comercio, nombreCliente, turnos);
		String asunto = "Tus proximos turnos en " + comercio.getNombre();
		return new EmailMessage(destinatario, asunto,
				renderer.renderHtml(PLANTILLA, modelo),
				renderer.renderText(PLANTILLA, modelo),
				comercio.getNombre());
	}

	/**
	 * Modelo de la plantilla. Se expone para poder probar el formateo de fechas
	 * sin renderizar Thymeleaf.
	 *
	 * @param comercio      comercio dueño de los turnos
	 * @param nombreCliente nombre del cliente para el saludo
	 * @param turnos        turnos a listar
	 * @return datos listos para la plantilla
	 */
	public MisTurnosMailModel construirModelo(Comercio comercio, String nombreCliente,
			List<Appointment> turnos) {
		List<MisTurnosMailModel.Turno> tarjetas = turnos.stream()
				.map(turno -> new MisTurnosMailModel.Turno(
						capitalizar(turno.getStartsAt().atZoneSameInstant(zone).format(FECHA)),
						turno.getStartsAt().atZoneSameInstant(zone).format(HORA),
						turno.getService().getName(),
						turno.getBarber().getName(),
						urlDeGestion(comercio.getSlug(), turno.getManageToken().toString())))
				.toList();
		return new MisTurnosMailModel(comercio.getNombre(), nombreCliente,
				"Toca \"Ver detalle\" para cancelar o reprogramar", tarjetas);
	}

	/** Link publico al turno: misma ruta que usa el front para gestionar por token. */
	private String urlDeGestion(String slug, String manageToken) {
		return properties.frontendBaseUrl() + "/b/" + slug + "/turno/" + manageToken;
	}

	private static String capitalizar(String texto) {
		if (texto == null || texto.isEmpty()) {
			return texto;
		}
		return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
	}
}
