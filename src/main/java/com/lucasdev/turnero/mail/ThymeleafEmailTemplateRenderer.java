package com.lucasdev.turnero.mail;

import org.springframework.stereotype.Component;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.util.Locale;

/**
 * Implementacion con Thymeleaf de las plantillas de mail.
 *
 * <p>Usa un motor propio (no el de la web) con dos resolutores: uno que agrega
 * {@code .html} y otro {@code .txt}, ambos sobre {@code templates/email/}. Asi
 * cada mail mantiene sus dos versiones con el mismo nombre base y el formato se
 * elige por metodo, no por nombre de archivo.</p>
 *
 * <p>El modelo se expone como {@code ${model}} y los textos se formatean con
 * locale {@code es-AR}.</p>
 */
@Component
public class ThymeleafEmailTemplateRenderer implements EmailTemplateRenderer {

	private static final String PREFIJO = "templates/email/";
	private static final Locale LOCALE = Locale.forLanguageTag("es-AR");

	private final SpringTemplateEngine htmlEngine;
	private final SpringTemplateEngine textEngine;

	public ThymeleafEmailTemplateRenderer() {
		this.htmlEngine = engine(TemplateMode.HTML, ".html");
		this.textEngine = engine(TemplateMode.TEXT, ".txt");
	}

	@Override
	public String renderHtml(String templateName, Object model) {
		return htmlEngine.process(templateName, context(model));
	}

	@Override
	public String renderText(String templateName, Object model) {
		return textEngine.process(templateName, context(model));
	}

	private static SpringTemplateEngine engine(TemplateMode mode, String suffix) {
		ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
		resolver.setPrefix(PREFIJO);
		resolver.setSuffix(suffix);
		resolver.setTemplateMode(mode);
		resolver.setCharacterEncoding("UTF-8");
		resolver.setCacheable(true);

		SpringTemplateEngine engine = new SpringTemplateEngine();
		engine.setTemplateResolver(resolver);
		return engine;
	}

	private static Context context(Object model) {
		Context context = new Context(LOCALE);
		context.setVariable("model", model);
		return context;
	}
}
