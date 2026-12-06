package com.lucasdev.turnero.service.customer;

import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Unico lugar donde se normalizan los datos de contacto de un cliente.
 *
 * <p>Si la normalizacion se copiara en cada servicio, dos caminos distintos
 * (reserva publica, panel admin, "Ver mis turnos") guardarian o buscarian
 * valores diferentes para la misma persona. Todo lo que entra a {@code customer}
 * o se compara contra esa tabla pasa por aca:</p>
 * <ul>
 *   <li><b>Email:</b> {@code trim} + minusculas (la base exige
 *       {@code customer_email_lower_chk}).</li>
 *   <li><b>Telefono:</b> solo digitos, con el codigo de pais incluido
 *       (ej. {@code +54 9 261 555-1234} queda {@code 5492615551234}).</li>
 * </ul>
 */
@Component
public class ContactNormalizer {

	/**
	 * Normaliza un email.
	 *
	 * @param email valor recibido por la API (puede ser null)
	 * @return email en minusculas sin espacios, o {@code null} si viene vacio
	 */
	public String email(String email) {
		if (email == null) {
			return null;
		}
		String limpio = email.trim().toLowerCase(Locale.ROOT);
		return limpio.isEmpty() ? null : limpio;
	}

	/**
	 * Normaliza un telefono dejando solo los digitos (codigo de pais incluido).
	 *
	 * @param phone valor recibido por la API (puede ser null)
	 * @return telefono solo con digitos, o {@code null} si no queda ningun digito
	 */
	public String phone(String phone) {
		if (phone == null) {
			return null;
		}
		String digitos = phone.replaceAll("[^0-9]", "");
		return digitos.isEmpty() ? null : digitos;
	}
}
