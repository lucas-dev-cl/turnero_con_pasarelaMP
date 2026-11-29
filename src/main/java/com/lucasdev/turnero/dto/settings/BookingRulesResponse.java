package com.lucasdev.turnero.dto.settings;

public record BookingRulesResponse(int slotIntervalMin, int minNoticeMin, int maxDaysAhead, int cancelNoticeMin,
		String timeZone) {
}
