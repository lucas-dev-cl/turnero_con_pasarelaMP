package com.lucasdev.turnero.dto.barber;

import java.math.BigDecimal;
import java.util.List;

public record AdminBarberResponse(Long id, String name, boolean active, List<Assignment> services,
		BigDecimal commissionPct) {

	public record Assignment(Long serviceId, String serviceName, boolean active) {
	}
}
