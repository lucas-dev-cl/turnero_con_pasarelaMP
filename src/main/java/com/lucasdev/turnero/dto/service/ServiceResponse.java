package com.lucasdev.turnero.dto.service;

import java.math.BigDecimal;
import java.util.List;

public record ServiceResponse(Long id, String name, Integer durationMin, BigDecimal price, List<ServicePromotionResponse> promotions) {
	public ServiceResponse(Long id, String name, Integer durationMin, BigDecimal price) {
		this(id, name, durationMin, price, List.of());
	}
}
