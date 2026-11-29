package com.lucasdev.turnero.dto.appointment;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record AvailabilityResponse(Long serviceId, LocalDate from, LocalDate to, int slotIntervalMin, List<Day> days) {

	public record Day(LocalDate date, List<Slot> slots) {
	}

	public record Slot(Long barberId, String barberName, OffsetDateTime start, OffsetDateTime end) {
	}
}
