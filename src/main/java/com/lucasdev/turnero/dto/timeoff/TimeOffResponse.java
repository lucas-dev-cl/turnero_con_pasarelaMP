package com.lucasdev.turnero.dto.timeoff;

import java.time.OffsetDateTime;

public record TimeOffResponse(Long id, Long barberId, String barberName, OffsetDateTime startsAt,
		OffsetDateTime endsAt, String reason) {
}
