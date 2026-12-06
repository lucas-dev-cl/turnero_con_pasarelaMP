package com.lucasdev.turnero.domain.payout;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.comercio.Comercio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Liquidacion: lo que el dueno le pago a un barbero por un conjunto de turnos.
 *
 * <p>{@code totalAmount} es una foto del monto al liquidar: aunque despues
 * cambie el porcentaje de comision del barbero, el historial no se altera.</p>
 */
@Entity
@Table(name = "barber_payout")
@Getter
@Setter
@NoArgsConstructor
public class BarberPayout {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "comercio_id", nullable = false)
	private Comercio comercio;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "barber_id", nullable = false)
	private Barber barber;

	@Column(name = "period_from", nullable = false)
	private LocalDate periodFrom;

	@Column(name = "period_to", nullable = false)
	private LocalDate periodTo;

	@Column(name = "appointments_count", nullable = false)
	private int appointmentsCount;

	@Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal totalAmount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private MetodoLiquidacion method;

	@Column(length = 300)
	private String notes;

	@Column(name = "paid_at", nullable = false)
	private OffsetDateTime paidAt = OffsetDateTime.now();
}
