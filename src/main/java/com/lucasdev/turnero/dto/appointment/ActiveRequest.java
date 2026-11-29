package com.lucasdev.turnero.dto.appointment;

import jakarta.validation.constraints.NotNull;

public record ActiveRequest(@NotNull Boolean active) {
}
