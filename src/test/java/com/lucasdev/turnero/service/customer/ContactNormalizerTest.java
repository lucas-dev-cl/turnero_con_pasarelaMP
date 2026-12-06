package com.lucasdev.turnero.service.customer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Normalizacion de contacto: es el unico lugar donde se decide como se guarda y
 * como se compara el email y el telefono de un cliente.
 */
class ContactNormalizerTest {

	private final ContactNormalizer normalizer = new ContactNormalizer();

	@Test
	void emailQuedaEnMinusculasYSinEspacios() {
		assertThat(normalizer.email("  Martina.Gomez@Correo.COM ")).isEqualTo("martina.gomez@correo.com");
	}

	@Test
	void emailVacioEsNull() {
		assertThat(normalizer.email("   ")).isNull();
		assertThat(normalizer.email(null)).isNull();
	}

	@Test
	void telefonoQuedaSoloConDigitos() {
		assertThat(normalizer.phone("+54 9 261 555-1234")).isEqualTo("5492615551234");
		assertThat(normalizer.phone("(0261) 555 1234")).isEqualTo("02615551234");
	}

	@Test
	void telefonoSinDigitosEsNull() {
		assertThat(normalizer.phone("sin numero")).isNull();
		assertThat(normalizer.phone(null)).isNull();
	}
}
