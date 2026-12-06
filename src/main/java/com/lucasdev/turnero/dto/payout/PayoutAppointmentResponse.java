package com.lucasdev.turnero.dto.payout;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Turno que entra (o va a entrar) en una liquidacion, con el monto que le
 * corresponde al barbero segun la comision copiada al atenderlo.
 */
public record PayoutAppointmentResponse(
		Long id,
		OffsetDateTime startsAt,
		OffsetDateTime endsAt,
		String serviceName,
		String customerName,
		BigDecimal price,
		BigDecimal discountAmount,
		BigDecimal commissionPct,
		BigDecimal barberAmount) {
}
