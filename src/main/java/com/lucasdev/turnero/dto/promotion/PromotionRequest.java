package com.lucasdev.turnero.dto.promotion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import com.lucasdev.turnero.domain.promotion.DiscountType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PromotionRequest(
		@NotBlank @Size(max = 80) String name,
		@NotNull DiscountType discountType,
		@NotNull @Positive BigDecimal discountValue,
		@NotNull LocalDate startsOn,
		@NotNull LocalDate endsOn,
		LocalTime startTime,
		LocalTime endTime,
		Set<Integer> weekdays,
		Set<Long> serviceIds) {
}
