package com.lucasdev.turnero.dto.payout;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.lucasdev.turnero.domain.payout.MetodoLiquidacion;

public record PayoutResponse(
		Long id,
		Long barberId,
		String barberName,
		LocalDate periodFrom,
		LocalDate periodTo,
		int appointmentsCount,
		BigDecimal totalAmount,
		MetodoLiquidacion method,
		String notes,
		OffsetDateTime paidAt) {
}
