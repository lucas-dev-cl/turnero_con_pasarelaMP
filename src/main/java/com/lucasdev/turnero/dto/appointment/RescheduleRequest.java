package com.lucasdev.turnero.dto.appointment;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.NotNull;

public record RescheduleRequest(@NotNull OffsetDateTime startsAt, Long barberId) {
}
