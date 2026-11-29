package com.lucasdev.turnero.dto.service;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ServiceRequest(
		@NotBlank @Size(max = 120) String name,
		@NotNull @Positive Integer durationMin,
		@NotNull @DecimalMin("0.00") BigDecimal price,
		Boolean active) {
}
