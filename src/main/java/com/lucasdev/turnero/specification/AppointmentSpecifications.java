package com.lucasdev.turnero.specification;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.appointment.AppointmentStatus;

import jakarta.persistence.criteria.Predicate;

/**
 * Especificaciones JPA para consultas dinámicas de Appointment.
 * 
 * <p>Esta clase contiene la lógica de Specification que se usa para
 * construir consultas dinámicas en el método search de AppointmentService.</p>
 */
public class AppointmentSpecifications {

	/**
	 * Construye una especificación para buscar citas con filtros opcionales.
	 * 
	 * <p>Filtros disponibles:</p>
	 * <ul>
	 *   <li><b>from:</b> Fecha de inicio del rango (inclusive)</li>
	 *   <li><b>to:</b> Fecha de fin del rango (exclusive)</li>
	 *   <li><b>barberId:</b> Filtrar por barbero específico</li>
	 *   <li><b>status:</b> Filtrar por estado de la cita</li>
	 *   <li><b>term:</b> Búsqueda por nombre o teléfono del cliente (case-insensitive)</li>
	 * </ul>
	 * 
	 * @param fromInstant Fecha de inicio del rango (opcional)
	 * @param toInstant Fecha de fin del rango (opcional)
	 * @param barberId ID del barbero (opcional)
	 * @param status Estado de la cita (opcional)
	 * @param term Término de búsqueda para cliente (opcional)
	 * @return Specification para usar con JPA Repository
	 */
	public static Specification<Appointment> withFilters(OffsetDateTime fromInstant, OffsetDateTime toInstant,
			Long barberId, AppointmentStatus status, String term) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();

			if (fromInstant != null) {
				predicates.add(cb.greaterThanOrEqualTo(root.get("startsAt"), fromInstant));
			}
			if (toInstant != null) {
				predicates.add(cb.lessThan(root.get("startsAt"), toInstant));
			}
			if (barberId != null) {
				predicates.add(cb.equal(root.get("barber").get("id"), barberId));
			}
			if (status != null) {
				predicates.add(cb.equal(root.get("status"), status));
			}
			if (term != null && !term.isBlank()) {
				String normalizedTerm = "%" + term.trim().toLowerCase() + "%";
				predicates.add(cb.or(
						cb.like(cb.lower(root.get("customer").get("name")), normalizedTerm),
						cb.like(root.get("customer").get("phone"), normalizedTerm)));
			}

			return cb.and(predicates.toArray(new Predicate[0]));
		};
	}
}
