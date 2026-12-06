package com.lucasdev.turnero.dto.appointment;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos para reservar un turno (web publica o panel admin).
 *
 * <p>{@code customerEmail} es obligatorio en todo turno nuevo: se guarda en
 * {@code appointment.contact_email} y es el destinatario de las confirmaciones y
 * recordatorios de ese turno. Tambien es la llave con la que el cliente ve sus
 * turnos en "Ver mis turnos", por eso se normaliza a minusculas antes de
 * guardarlo.</p>
 *
 * <p>El email no reemplaza al del cliente ({@code customer.email}): ese queda
 * como el primer email conocido y no se sobrescribe nunca.</p>
 */
public record CreateAppointmentRequest(
		@NotNull Long serviceId,
		@NotNull Long barberId,
		@NotNull OffsetDateTime startsAt,
		@NotBlank @Size(max = 120) String customerName,
		@NotBlank @Size(max = 30) String customerPhone,
		@NotBlank @Email @Size(max = 254) String customerEmail) {
}
