package com.lucasdev.turnero.service.comercio;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Normalizacion del slug publico: el front manda el nombre del comercio y el back
 * lo lleva al formato guardado en {@code comercio.slug}.
 */
class ComercioPublicoResolverTest {

	@Test
	void nombreConEspaciosYMayusculasLlegaAlSlug() {
		assertThat(ComercioPublicoResolver.normalizar("Peluqueria Demo")).isEqualTo("peluqueria-demo");
	}

	@Test
	void sacaAcentosYSimbolos() {
		assertThat(ComercioPublicoResolver.normalizar("  Barbería Ñandú!! ")).isEqualTo("barberia-nandu");
	}

	@Test
	void colapsaSeparadoresRepetidos() {
		assertThat(ComercioPublicoResolver.normalizar("Don  Julio -- Hair")).isEqualTo("don-julio-hair");
	}

	@Test
	void valorSinContenidoQuedaVacio() {
		assertThat(ComercioPublicoResolver.normalizar(null)).isEmpty();
		assertThat(ComercioPublicoResolver.normalizar("!!!")).isEmpty();
	}
}
