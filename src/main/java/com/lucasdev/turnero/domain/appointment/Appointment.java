package com.lucasdev.turnero.domain.appointment;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.domain.comercio.Comercio;
import com.lucasdev.turnero.domain.customer.Customer;
import com.lucasdev.turnero.domain.promotion.Promotion;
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
 * Turno agendado
 */
@Entity
@Table(name = "appointment")
@Getter
@Setter
@NoArgsConstructor
public class Appointment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "barber_id", nullable = false)
	private Barber barber;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "service_id", nullable = false)
	private ServiceOffering service;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "customer_id", nullable = false)
	private Customer customer;

	/**
	 * Email de contacto de este turno.
	 *
	 * <p>Es un dato del turno, no del cliente: es el destinatario de las
	 * confirmaciones y recordatorios y la llave con la que "Ver mis turnos"
	 * decide que turnos mostrar. Dos turnos del mismo telefono pueden tener
	 * emails distintos y cada uno se muestra solo a su email.</p>
	 *
	 * <p>Se guarda normalizado (minusculas, sin espacios) porque la base exige
	 * {@code appointment_email_lower_chk}. Es {@code null} solo en los turnos
	 * historicos: la API lo exige al crear un turno nuevo.</p>
	 */
	@Column(name = "contact_email", length = 254)
	private String contactEmail;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "comercio_id", nullable = false)
	private Comercio comercio;

	@Column(name = "starts_at", nullable = false)
	private OffsetDateTime startsAt;

	@Column(name = "ends_at", nullable = false)
	private OffsetDateTime endsAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	// Estado inicial: turno pendiente (reservado, todavía no atendido).
	private AppointmentStatus status = AppointmentStatus.COMPLETED;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private AppointmentSource source = AppointmentSource.WEB;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	// Promocion aplicada al reservar (null si el descuento es manual o no hay descuento)
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "promotion_id")
	private Promotion promotion;

	@Column(name = "discount_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal discountAmount = BigDecimal.ZERO;

	@Column(name = "discount_reason")
	private String discountReason;

	// Copia del porcentaje del barbero al completar el turno
	@Column(name = "commission_pct", precision = 5, scale = 2)
	private BigDecimal commissionPct;

	// Liquidacion al barbero que incluye este turno (null = pendiente de liquidar)
	@Column(name = "payout_id")
	private Long payoutId;

	// Token para manejar el turno
	@Column(name = "manage_token", nullable = false, unique = true)
	private UUID manageToken = UUID.randomUUID();

	@Column(name = "created_at", nullable = false)
	private OffsetDateTime createdAt = OffsetDateTime.now();
}
