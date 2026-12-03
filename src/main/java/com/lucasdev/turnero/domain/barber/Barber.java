package com.lucasdev.turnero.domain.barber;

import com.lucasdev.turnero.domain.comercio.Comercio;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Barbero/empleado
 */
@Entity
@Table(name = "barber")
@Getter
@Setter
@NoArgsConstructor
public class Barber {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private boolean active = true;

	// Porcentaje de comision del barbero (la del local es 100 - commissionPct)
	@Column(name = "commission_pct", nullable = false, precision = 5, scale = 2)
	private BigDecimal commissionPct = new BigDecimal("50");

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "comercio_id", nullable = false)
	private Comercio comercio;

	// Barber: lado inverso de la relación (LAZY por defecto)
	@OneToMany(mappedBy = "barber")
	private List<BarberService> assignments = new ArrayList<>();

	public Barber(String name) {
		this.name = name;
	}
}
