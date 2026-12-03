package com.lucasdev.turnero.domain.promotion;

import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.domain.comercio.Comercio;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Promocion de descuento. Las promociones no se borran: se desactivan.
 *
 * <p>Sin dias cargados aplica a todos los dias; sin servicios cargados aplica a todos los servicios;
 * sin franja horaria aplica a toda la jornada.</p>
 */
@Entity
@Table(name = "promotion")
@Getter
@Setter
@NoArgsConstructor
public class Promotion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "discount_type", nullable = false)
	private DiscountType discountType;

	@Column(name = "discount_value", nullable = false, precision = 10, scale = 2)
	private BigDecimal discountValue;

	@Column(name = "starts_on", nullable = false)
	private LocalDate startsOn;

	@Column(name = "ends_on", nullable = false)
	private LocalDate endsOn;

	@Column(name = "start_time")
	private LocalTime startTime;

	@Column(name = "end_time")
	private LocalTime endTime;

	@Column(nullable = false)
	private boolean active = true;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "comercio_id", nullable = false)
	private Comercio comercio;

	// Dias ISO (1 = lunes). Vacio = todos los dias
	@ElementCollection(fetch = FetchType.LAZY)
	@CollectionTable(name = "promotion_weekday", joinColumns = @JoinColumn(name = "promotion_id"))
	@Column(name = "weekday", nullable = false)
	private Set<Integer> weekdays = new HashSet<>();

	// Servicios alcanzados. Vacio = todos los servicios
	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "promotion_service",
			joinColumns = @JoinColumn(name = "promotion_id"),
			inverseJoinColumns = @JoinColumn(name = "service_id"))
	private Set<ServiceOffering> services = new HashSet<>();
}
