package com.lucasdev.turnero.dto.payout;

import java.math.BigDecimal;

/** Lo que se le debe a un barbero: turnos atendidos todavia sin liquidar. */
public record PendingPayoutResponse(
		Long barberId,
		String barberName,
		Long appointmentsCount,
		BigDecimal totalAmount) {
}
