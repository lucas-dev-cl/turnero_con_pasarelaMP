package com.lucasdev.turnero.service.myappointments;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Limite de intentos de "Ver mis turnos": 5 pedidos cada 15 minutos por clave.
 */
class InMemoryRequestRateLimiterTest {

	private final MutableClock clock = new MutableClock(Instant.parse("2026-01-01T10:00:00Z"));
	private final InMemoryRequestRateLimiter limiter = new InMemoryRequestRateLimiter(clock);

	@Test
	void permiteCincoIntentosYBloqueaElSexto() {
		String clave = "phone:5492615551234";
		for (int intento = 1; intento <= InMemoryRequestRateLimiter.LIMITE; intento++) {
			assertThat(limiter.tryConsume(clave)).as("intento %s", intento).isTrue();
		}
		assertThat(limiter.tryConsume(clave)).isFalse();
	}

	@Test
	void cadaClaveTieneSuPropioContador() {
		for (int intento = 1; intento <= InMemoryRequestRateLimiter.LIMITE; intento++) {
			limiter.tryConsume("ip:190.1.2.3");
		}
		assertThat(limiter.tryConsume("ip:190.1.2.3")).isFalse();
		assertThat(limiter.tryConsume("ip:190.9.9.9")).isTrue();
	}

	@Test
	void vuelveAPermitirCuandoLaVentanaVence() {
		String clave = "ip:190.1.2.3";
		for (int intento = 1; intento <= InMemoryRequestRateLimiter.LIMITE; intento++) {
			limiter.tryConsume(clave);
		}
		assertThat(limiter.tryConsume(clave)).isFalse();

		clock.avanzar(InMemoryRequestRateLimiter.VENTANA.plusMinutes(1));
		assertThat(limiter.tryConsume(clave)).isTrue();
	}

	/** Reloj controlable por el test (el servicio recibe un {@code Clock}). */
	private static final class MutableClock extends Clock {

		private Instant instante;

		private MutableClock(Instant instante) {
			this.instante = instante;
		}

		void avanzar(Duration duracion) {
			instante = instante.plus(duracion);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return instante;
		}
	}
}
