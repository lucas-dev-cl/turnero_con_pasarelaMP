package com.lucasdev.turnero.dto.settings;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SettingsRequest(
		@NotNull @Positive Integer slotIntervalMin,
		@NotNull @Min(0) Integer minNoticeMin,
		@NotNull @Positive Integer maxDaysAhead,
		@NotNull @Min(0) Integer cancelNoticeMin) {
}
