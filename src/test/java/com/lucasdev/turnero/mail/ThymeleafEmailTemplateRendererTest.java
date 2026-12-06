package com.lucasdev.turnero.mail;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Renderiza las plantillas reales de {@code templates/email/}: si una expresion
 * esta mal, Thymeleaf falla y el mail no sale.
 */
class ThymeleafEmailTemplateRendererTest {

	private final ThymeleafEmailTemplateRenderer renderer = new ThymeleafEmailTemplateRenderer();

	private static MisTurnosMailModel modelo() {
		return new MisTurnosMailModel("Peluqueria Demo", "Martina Gomez", "Toca Ver detalle para cancelar", List.of(
				new MisTurnosMailModel.Turno("Lunes 10 de febrero", "10:00", "Corte clasico", "Juan",
						"https://turnero.test/b/peluqueria-demo/turno/550e8400")));
	}

	@Test
	void htmlTieneUnaTarjetaPorTurnoConSuLink() {
		String html = renderer.renderHtml("mis-turnos", modelo());

		assertThat(html).contains("Lunes 10 de febrero").contains("10:00").contains("Corte clasico")
				.contains("Juan").contains("https://turnero.test/b/peluqueria-demo/turno/550e8400")
				.contains("Ver detalle");
	}

	@Test
	void textoPlanoTieneLosMismosDatosYLink() {
		String texto = renderer.renderText("mis-turnos", modelo());

		assertThat(texto).contains("Martina Gomez").contains("Lunes 10 de febrero").contains("Corte clasico")
				.contains("https://turnero.test/b/peluqueria-demo/turno/550e8400");
	}
}
