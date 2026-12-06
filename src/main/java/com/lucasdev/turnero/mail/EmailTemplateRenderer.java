package com.lucasdev.turnero.mail;

/**
 * Renderiza las plantillas de mail a HTML y a texto plano.
 *
 * <p>Es una interfaz para que quien arma un mail no sepa de Thymeleaf y para
 * poder sustituirla en tests. Las plantillas viven en
 * {@code src/main/resources/templates/email/} con el mismo nombre y distinta
 * extension: {@code mis-turnos.html} y {@code mis-turnos.txt}.</p>
 */
public interface EmailTemplateRenderer {

	/**
	 * Renderiza la version HTML.
	 *
	 * @param templateName nombre sin extension (ej. {@code mis-turnos})
	 * @param model        datos de la plantilla, accesibles como {@code ${model}}
	 * @return HTML listo para enviar
	 */
	String renderHtml(String templateName, Object model);

	/**
	 * Renderiza la version de texto plano.
	 *
	 * @param templateName nombre sin extension (ej. {@code mis-turnos})
	 * @param model        mismos datos que la version HTML
	 * @return texto listo para enviar
	 */
	String renderText(String templateName, Object model);
}
