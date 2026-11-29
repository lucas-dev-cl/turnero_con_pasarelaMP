package com.lucasdev.turnero.dto.workingHours;

import java.time.LocalTime;
import java.util.List;

public record WorkingHoursResponse(Long barberId, List<Hour> hours) {

	public record Hour(Long id, Integer weekday, LocalTime startTime, LocalTime endTime) {
	}
}
