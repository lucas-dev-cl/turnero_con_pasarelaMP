package com.lucasdev.turnero.service.myappointments;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Limite de intentos en memoria: 5 pedidos cada 15 minutos por clave.
 *
 * <p>Alcanza para esta aplicacion (una instancia) y no agrega dependencias. Cada
 * clave guarda las marcas de tiempo de sus ultimos intentos y descarta las que
 * salieron de la ventana; cada tanto se limpian las claves inactivas para que el
 * mapa no crezca sin limite.</p>
 *
 * <p>Limitacion conocida: con varias instancias el limite no se comparte. Cuando
 * haga falta, se reemplaza por una implementacion con Redis respetando
 * {@link RequestRateLimiter}.</p>
 */
@Component
public class InMemoryRequestRateLimiter implements RequestRateLimiter {

	/** Intentos permitidos por ventana. */
	static final int LIMITE = 5;
	/** Ventana de conteo. */
	static final Duration VENTANA = Duration.ofMinutes(15);
	/** Cada cuantas consultas se purgan las claves vencidas. */
	private static final int CADA_PURGA = 500;

	private final ConcurrentHashMap<String, Deque<Instant>> intentos = new ConcurrentHashMap<>();
	private final Clock clock;
	private final AtomicInteger consultas = new AtomicInteger();

	public InMemoryRequestRateLimiter(Clock clock) {
		this.clock = clock;
	}

	@Override
	public boolean tryConsume(String clave) {
		Instant ahora = clock.instant();
		boolean[] permitido = { false };

		intentos.compute(clave, (k, previos) -> {
			Deque<Instant> marcas = previos == null ? new ArrayDeque<>() : previos;
			Instant desde = ahora.minus(VENTANA);
			while (!marcas.isEmpty() && marcas.peekFirst().isBefore(desde)) {
				marcas.pollFirst();
			}
			if (marcas.size() < LIMITE) {
				marcas.addLast(ahora);
				permitido[0] = true;
			}
			return marcas;
		});

		if (consultas.incrementAndGet() % CADA_PURGA == 0) {
			purgar(ahora.minus(VENTANA));
		}
		return permitido[0];
	}

	/** Saca del mapa las claves sin intentos dentro de la ventana. */
	private void purgar(Instant desde) {
		intentos.entrySet().removeIf(entry -> {
			Deque<Instant> marcas = entry.getValue();
			Instant ultima = marcas.peekLast();
			return ultima == null || ultima.isBefore(desde);
		});
	}
}
