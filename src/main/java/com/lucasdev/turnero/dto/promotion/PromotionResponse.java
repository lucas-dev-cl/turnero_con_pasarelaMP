package com.lucasdev.turnero.dto.promotion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.lucasdev.turnero.domain.promotion.DiscountType;

public record PromotionResponse(Long id, String name, DiscountType discountType, BigDecimal discountValue,
		LocalDate startsOn, LocalDate endsOn, LocalTime startTime, LocalTime endTime, List<Integer> weekdays,
		List<Long> serviceIds, boolean active) {
}
