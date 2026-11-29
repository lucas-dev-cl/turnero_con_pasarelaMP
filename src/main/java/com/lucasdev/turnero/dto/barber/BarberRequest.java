package com.lucasdev.turnero.dto.barber;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BarberRequest(
		@NotBlank @Size(max = 120) String name,
		Boolean active,
		@Valid List<Assignment> services,
		@DecimalMin("0.00") @DecimalMax("100.00") BigDecimal commissionPct) {

	public record Assignment(@NotNull Long serviceId, Boolean active) {
	}
}
