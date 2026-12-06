package com.lucasdev.turnero.dto.myappointments;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Pedido de "Ver mis turnos": el cliente se identifica con el email y el
 * telefono con los que reservo.
 *
 * <p>Los dos datos son obligatorios: es la unica forma de que el mail llegue a
 * quien corresponde. El telefono se normaliza en el servicio antes de buscarlo.</p>
 *
 * @param email correo del cliente (se normaliza a minusculas)
 * @param phone telefono tal como lo escribe el cliente (se deja solo los digitos)
 */
public record MyAppointmentsRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(max = 40) String phone) {
}
