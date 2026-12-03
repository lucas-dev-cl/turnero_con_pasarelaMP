package com.lucasdev.turnero.dto.appointment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.lucasdev.turnero.domain.appointment.AppointmentSource;
import com.lucasdev.turnero.domain.appointment.AppointmentStatus;
import com.lucasdev.turnero.domain.pagoMp.EstadoPago;

public record AdminAppointmentResponse(Long id, UUID manageToken, Long serviceId, String serviceName, Long barberId,
		String barberName, Long customerId, String customerName, String customerPhone, OffsetDateTime startsAt,
		OffsetDateTime endsAt, AppointmentStatus status, AppointmentSource source, BigDecimal price,
		BigDecimal discountAmount, BigDecimal finalPrice, Long promotionId, String promotionName,
		String discountReason, BigDecimal commissionPct, OffsetDateTime createdAt, EstadoPago paymentStatus) {
}
