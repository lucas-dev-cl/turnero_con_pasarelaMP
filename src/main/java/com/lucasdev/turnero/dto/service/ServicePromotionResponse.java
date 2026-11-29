package com.lucasdev.turnero.dto.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ServicePromotionResponse(
	Long id,
	String name,
	String discountType,
	BigDecimal discountValue,
	LocalDate startsOn,
	LocalDate endsOn,
	LocalTime startTime,
	LocalTime endTime,
	List<Integer> weekdays
) {
}
