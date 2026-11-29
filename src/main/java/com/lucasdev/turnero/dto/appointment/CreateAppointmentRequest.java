package com.lucasdev.turnero.dto.appointment;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAppointmentRequest(
		@NotNull Long serviceId,
		@NotNull Long barberId,
		@NotNull OffsetDateTime startsAt,
		@NotBlank @Size(max = 120) String customerName,
		@NotBlank @Size(max = 30) String customerPhone) {
}
