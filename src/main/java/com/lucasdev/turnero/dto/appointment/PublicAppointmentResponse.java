package com.lucasdev.turnero.dto.appointment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.lucasdev.turnero.domain.appointment.AppointmentStatus;

public record PublicAppointmentResponse(Long id, UUID manageToken, Long serviceId, String serviceName, Long barberId,
		String barberName, String customerName, OffsetDateTime startsAt, OffsetDateTime endsAt,
		AppointmentStatus status, BigDecimal price, BigDecimal discountAmount, BigDecimal finalPrice,
		String promotionName) {
}
