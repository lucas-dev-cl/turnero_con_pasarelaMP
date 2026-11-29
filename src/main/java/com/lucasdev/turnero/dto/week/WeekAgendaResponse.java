package com.lucasdev.turnero.dto.week;

import com.lucasdev.turnero.dto.appointment.AdminAppointmentResponse;

import java.time.LocalDate;
import java.util.List;

public record WeekAgendaResponse(LocalDate from, LocalDate to, List<Day> days) {

	public record Day(LocalDate date, List<AdminAppointmentResponse> appointments) {
	}
}
