package com.lucasdev.turnero.dto.payout;

import java.time.LocalDate;

import com.lucasdev.turnero.domain.payout.MetodoLiquidacion;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Liquidacion de turnos pendientes.
 *
 * @param barberId barbero al que se le paga
 * @param hasta    fecha limite (inclusive); null liquida todo lo pendiente
 * @param method   medio de pago
 * @param notes    nota libre para el historial
 */
public record SettlePayoutRequest(
		@NotNull Long barberId,
		LocalDate hasta,
		@NotNull MetodoLiquidacion method,
		@Size(max = 300) String notes) {
}
