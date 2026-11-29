package com.lucasdev.turnero.dto.settings;

public record SettingsResponse(int slotIntervalMin, int minNoticeMin, int maxDaysAhead, int cancelNoticeMin) {
}
