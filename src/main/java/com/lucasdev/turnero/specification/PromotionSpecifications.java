package com.lucasdev.turnero.specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.lucasdev.turnero.domain.promotion.Promotion;

import jakarta.persistence.criteria.Predicate;

/**
 * Especificaciones JPA para el listado paginado de promociones.
 */
public final class PromotionSpecifications {

	private PromotionSpecifications() {
	}

	public static Specification<Promotion> withFilters(Boolean active, String term, LocalDate validOn,
													   Long comercioId) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();

			// Siempre primero: acota al comercio del token
			predicates.add(cb.equal(root.get("comercio").get("id"), comercioId));

			if (active != null) {
				predicates.add(cb.equal(root.get("active"), active));
			}
			if (term != null && !term.isBlank()) {
				predicates.add(cb.like(cb.lower(root.get("name")), "%" + term.trim().toLowerCase() + "%"));
			}
			if (validOn != null) {
				predicates.add(cb.lessThanOrEqualTo(root.get("startsOn"), validOn));
				predicates.add(cb.greaterThanOrEqualTo(root.get("endsOn"), validOn));
			}

			return cb.and(predicates.toArray(new Predicate[0]));
		};
	}

}
