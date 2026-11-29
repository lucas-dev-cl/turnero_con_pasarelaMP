package com.lucasdev.turnero.dto.appointment;

import com.lucasdev.turnero.domain.appointment.AppointmentStatus;

import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(@NotNull AppointmentStatus status) {
}
