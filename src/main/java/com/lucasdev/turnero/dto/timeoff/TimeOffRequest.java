package com.lucasdev.turnero.dto.timeoff;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotNull;

public record TimeOffRequest(Long barberId, @NotNull OffsetDateTime startsAt, @NotNull OffsetDateTime endsAt,
		String reason) {
}
