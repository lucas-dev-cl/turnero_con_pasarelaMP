package com.lucasdev.turnero.dto.myappointments;

/**
 * Respuesta de "Ver mis turnos".
 *
 * <p>Es siempre el mismo texto, exista o no el cliente y tenga o no turnos: la
 * respuesta no puede usarse para averiguar si un email/telefono esta registrado.</p>
 *
 * @param message mensaje generico para el cliente
 */
public record MyAppointmentsResponse(String message) {
}
