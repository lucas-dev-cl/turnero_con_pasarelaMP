package com.lucasdev.turnero.dto.workingHours;

import java.time.LocalTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record WorkingHoursRequest(@NotNull @Valid List<Hour> hours) {

	public record Hour(
			@NotNull @Min(1) @Max(7) Integer weekday,
			@NotNull LocalTime startTime,
			@NotNull LocalTime endTime) {
	}
}
