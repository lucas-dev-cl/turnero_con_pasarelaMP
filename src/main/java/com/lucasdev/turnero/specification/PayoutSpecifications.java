package com.lucasdev.turnero.specification;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.lucasdev.turnero.domain.payout.BarberPayout;

import jakarta.persistence.criteria.Predicate;

/**
 * Especificaciones JPA para el historial de liquidaciones.
 *
 * <p>El comercio siempre filtra: es el limite del inquilino, no un opcional.</p>
 */
public final class PayoutSpecifications {

	private PayoutSpecifications() {
	}

	public static Specification<BarberPayout> withFilters(Long comercioId, Long barberId) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			predicates.add(cb.equal(root.get("comercio").get("id"), comercioId));
			if (barberId != null) {
				predicates.add(cb.equal(root.get("barber").get("id"), barberId));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
	}
}
