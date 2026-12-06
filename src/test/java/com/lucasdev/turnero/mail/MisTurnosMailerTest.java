package com.lucasdev.turnero.mail;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.domain.comercio.Comercio;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Armado del mail "Tus turnos": fechas en la zona del comercio, link por turno y
 * versiones HTML/texto.
 */
class MisTurnosMailerTest {

	private static final MailProperties PROPIEDADES = new MailProperties(false, "no-reply@turnero.test",
			"Turnero", "https://turnero.test");

	private final MisTurnosMailer mailer = new MisTurnosMailer(new RendererStub(), PROPIEDADES,
			"America/Argentina/Buenos_Aires");

	@Test
	void formateaFechaYHoraEnLaZonaDelComercio() {
		Appointment turno = turno("2025-02-10T13:00:00Z"); // 10:00 en Buenos Aires

		MisTurnosMailModel modelo = mailer.construirModelo(comercio(), "Martina Gomez", List.of(turno));

		assertThat(modelo.getTurnos()).hasSize(1);
		assertThat(modelo.getTurnos().get(0).getFecha()).isEqualTo("Lunes 10 de febrero");
		assertThat(modelo.getTurnos().get(0).getHora()).isEqualTo("10:00");
		assertThat(modelo.getTurnos().get(0).getServicio()).isEqualTo("Corte clasico");
		assertThat(modelo.getTurnos().get(0).getBarbero()).isEqualTo("Juan");
	}

	@Test
	void linkDeDetalleLlevaElManageTokenEnLaRutaDelFront() {
		Appointment turno = turno("2025-02-10T13:00:00Z");

		MisTurnosMailModel modelo = mailer.construirModelo(comercio(), "Martina Gomez", List.of(turno));

		assertThat(modelo.getTurnos().get(0).getUrl())
				.isEqualTo("https://turnero.test/b/peluqueria-demo/turno/" + turno.getManageToken());
	}

	@Test
	void armaAsuntoYLasDosVersionesDelCuerpo() {
		RendererStub renderer = new RendererStub();
		MisTurnosMailer conStub = new MisTurnosMailer(renderer, PROPIEDADES, "America/Argentina/Buenos_Aires");

		EmailMessage mensaje = conStub.armar(comercio(), "martina@correo.com", "Martina Gomez",
				List.of(turno("2025-02-10T13:00:00Z")));

		assertThat(mensaje.to()).isEqualTo("martina@correo.com");
		assertThat(mensaje.subject()).isEqualTo("Tus proximos turnos en Peluqueria Demo");
		assertThat(mensaje.htmlBody()).isEqualTo("<html>stub</html>");
		assertThat(mensaje.textBody()).isEqualTo("texto stub");
		assertThat(mensaje.fromName()).isEqualTo("Peluqueria Demo");
		assertThat(renderer.htmlTemplate).isEqualTo("mis-turnos");
		assertThat(renderer.textTemplate).isEqualTo("mis-turnos");
	}

	private static Comercio comercio() {
		Comercio comercio = new Comercio("Peluqueria Demo", "dueno@turnero.test");
		comercio.setSlug("peluqueria-demo");
		return comercio;
	}

	private static Appointment turno(String startsAt) {
		ServiceOffering servicio = new ServiceOffering();
		servicio.setName("Corte clasico");
		Barber barbero = new Barber("Juan");
		Appointment turno = new Appointment();
		turno.setService(servicio);
		turno.setBarber(barbero);
		turno.setStartsAt(OffsetDateTime.parse(startsAt));
		turno.setManageToken(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"));
		return turno;
	}

	/** Renderer de prueba: no usa Thymeleaf, solo registra lo que recibe. */
	private static final class RendererStub implements EmailTemplateRenderer {

		private String htmlTemplate;
		private String textTemplate;

		@Override
		public String renderHtml(String templateName, Object model) {
			htmlTemplate = templateName;
			return "<html>stub</html>";
		}

		@Override
		public String renderText(String templateName, Object model) {
			textTemplate = templateName;
			return "texto stub";
		}
	}
}
