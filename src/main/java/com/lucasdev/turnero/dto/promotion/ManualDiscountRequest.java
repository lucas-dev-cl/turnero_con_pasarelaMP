package com.lucasdev.turnero.dto.promotion;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ManualDiscountRequest(@NotNull @Positive BigDecimal amount, @NotBlank @Size(max = 200) String reason) {
}
