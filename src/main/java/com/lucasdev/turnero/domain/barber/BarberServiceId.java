package com.lucasdev.turnero.domain.barber;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class BarberServiceId implements Serializable {

	@Column(name = "barber_id")
	private Long barberId;

	@Column(name = "service_id")
	private Long serviceId;
}
