package com.lucasdev.turnero.mail;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Arma el envio de mails: que implementacion de {@link EmailSender} se usa y en
 * que pool corre.
 *
 * <ul>
 *   <li>{@code app.mail.enabled=true} → {@link SmtpEmailSender}.</li>
 *   <li>{@code false} (default) → {@link LogEmailSender}.</li>
 *   <li>El pool {@code mailExecutor} es chico y acotado a proposito: los mails no
 *       son criticos y no deben competir con las requests ni crecer sin control.</li>
 * </ul>
 */
@Configuration
@EnableAsync
@EnableConfigurationProperties(MailProperties.class)
public class MailConfig {

	/**
	 * Pool de envio. Core 2 / max 4 con cola corta: si se llena, el envio se
	 * rechaza y queda registrado como error en {@link EmailDispatcher}.
	 */
	@Bean("mailExecutor")
	public ThreadPoolTaskExecutor mailExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(2);
		executor.setMaxPoolSize(4);
		executor.setQueueCapacity(50);
		executor.setThreadNamePrefix("mail-");
		executor.setWaitForTasksToCompleteOnShutdown(true);
		executor.setAwaitTerminationSeconds(10);
		return executor;
	}

	/** Envio real, habilitado solo con {@code app.mail.enabled=true}. */
	@Bean
	@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "true")
	public EmailSender smtpEmailSender(JavaMailSender mailSender, MailProperties properties) {
		return new SmtpEmailSender(mailSender, properties);
	}

	/** Default: registra el mail en el log y no envia nada. */
	@Bean
	@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "false", matchIfMissing = true)
	public EmailSender logEmailSender() {
		return new LogEmailSender();
	}
}
