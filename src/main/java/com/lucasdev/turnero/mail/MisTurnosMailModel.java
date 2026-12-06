package com.lucasdev.turnero.mail;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * Datos de la plantilla "Tus turnos".
 *
 * <p>Es un POJO con getters (no un record) para que Thymeleaf acceda a las
 * propiedades sin depender del soporte de records del motor de expresiones.
 * Las fechas y horas llegan ya formateadas en la zona del comercio y en
 * {@code es-AR}: la plantilla solo las muestra.</p>
 */
@Getter
@AllArgsConstructor
public class MisTurnosMailModel {

	private final String nombreComercio;
	private final String nombreCliente;
	private final String preheader;
	private final List<Turno> turnos;

	/**
	 * Una tarjeta de turno dentro del mail.
	 *
	 * @param fecha    fecha larga (ej. "Lunes 10 de febrero")
	 * @param hora     hora de inicio (ej. "10:00")
	 * @param servicio nombre del servicio
	 * @param barbero  nombre del barbero
	 * @param url      link a la pagina de gestion del turno (manage_token)
	 */
	@Getter
	@AllArgsConstructor
	public static class Turno {
		private final String fecha;
		private final String hora;
		private final String servicio;
		private final String barbero;
		private final String url;
	}
}
