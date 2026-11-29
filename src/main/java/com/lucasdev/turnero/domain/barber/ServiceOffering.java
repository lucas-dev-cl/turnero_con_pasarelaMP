package com.lucasdev.turnero.domain.barber;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import com.lucasdev.turnero.domain.promotion.Promotion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Servicio ofrecido por el barbero
 */
@Entity
@Table(name = "service")
@Getter
@Setter
@NoArgsConstructor
public class ServiceOffering {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@Column(name = "duration_min", nullable = false)
	private Integer durationMin;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@Column(nullable = false)
	private boolean active = true;

	@ManyToMany(mappedBy = "services", fetch = FetchType.LAZY)
	private Set<Promotion> promotions = new HashSet<>();
}
