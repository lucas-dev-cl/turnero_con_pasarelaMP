package com.lucasdev.turnero.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Reloj de la aplicacion.
 *
 * <p>Se inyecta un {@link Clock} en lugar de llamar a {@code now()} dentro de los
 * servicios: asi los tests pueden fijar la hora y comprobar, por ejemplo, que
 * "Ver mis turnos" solo manda los turnos futuros. La zona es la del negocio
 * ({@code turnero.time-zone}), la misma que usan los horarios de atencion.</p>
 */
@Configuration
public class ClockConfig {

	@Bean
	public Clock clock(@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone) {
		return Clock.system(ZoneId.of(timeZone));
	}
}
