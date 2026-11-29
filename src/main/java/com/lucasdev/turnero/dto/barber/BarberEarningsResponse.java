package com.lucasdev.turnero.dto.barber;

import java.math.BigDecimal;

public record BarberEarningsResponse(
	Long barberId,
	String barberName,
	BigDecimal totalRevenue,
	BigDecimal totalDiscount,
	BigDecimal netRevenue,
	BigDecimal barberCommission,
	BigDecimal shopRevenue
) {
}
