package com.lucasdev.turnero.domain.barber;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Asignación de un barbero a un servicio
 */
@Entity
@Table(name = "barber_service")
@Getter
@Setter
@NoArgsConstructor
public class BarberService {

	@EmbeddedId
	private BarberServiceId id = new BarberServiceId();

	@MapsId("barberId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "barber_id")
	private Barber barber;

	@MapsId("serviceId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "service_id")
	private ServiceOffering service;

	@Column(nullable = false)
	private boolean active = true;

	public static BarberService of(Barber barber, ServiceOffering service, boolean active) {
		BarberService assignment = new BarberService();
		assignment.setId(new BarberServiceId(barber.getId(), service.getId()));
		assignment.setBarber(barber);
		assignment.setService(service);
		assignment.setActive(active);
		return assignment;
	}
}
