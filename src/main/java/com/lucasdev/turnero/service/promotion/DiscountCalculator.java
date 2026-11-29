package com.lucasdev.turnero.service.promotion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import java.util.Set;

import com.lucasdev.turnero.domain.promotion.DiscountType;
import com.lucasdev.turnero.domain.promotion.Promotion;
import com.lucasdev.turnero.domain.barber.ServiceOffering;

/**
 * Decide si una promocion aplica, calcula su descuento y elige la mejor. Sin estado y sin base de datos.
 *
 * <p>Una promocion aplica cuando esta activa, la fecha de inicio del turno (en la zona del negocio)
 * cae dentro de la vigencia, el dia esta incluido (o no hay dias cargados), el servicio esta incluido
 * (o no hay servicios cargados) y la hora de inicio cae en la franja (o no hay franja).</p>
 */
public final class DiscountCalculator {

	private static final BigDecimal HUNDRED = new BigDecimal("100");

	private DiscountCalculator() {
	}

	public record Applied(Promotion promotion, BigDecimal amount) {
	}

	public static boolean applies(Promotion promotion, ServiceOffering service, OffsetDateTime startsAt, ZoneId zone) {
		if (promotion == null || !promotion.isActive()) {
			return false;
		}

		LocalDate date = startsAt.atZoneSameInstant(zone).toLocalDate();

		// Vigencia por fecha
		if (date.isBefore(promotion.getStartsOn()) || date.isAfter(promotion.getEndsOn())) {
			return false;
		}

		// Dias alcanzados (vacio = todos)
		Set<Integer> weekdays = promotion.getWeekdays();
		if (weekdays != null && !weekdays.isEmpty() && !weekdays.contains(date.getDayOfWeek().getValue())) {
			return false;
		}

		// Servicios alcanzados (vacio = todos)
		Set<ServiceOffering> promotionServices = promotion.getServices();
		if (promotionServices != null && !promotionServices.isEmpty()
				&& promotionServices.stream().noneMatch(item -> item.getId().equals(service.getId()))) {
			return false;
		}

		// Franja horaria (sin horas = toda la jornada)
		LocalTime startTime = promotion.getStartTime();
		LocalTime endTime = promotion.getEndTime();
		if (startTime != null && endTime != null) {
			LocalTime time = startsAt.atZoneSameInstant(zone).toLocalTime();
			if (time.isBefore(startTime) || !time.isBefore(endTime)) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Monto del descuento sobre el precio de lista. PERCENT: precio * valor / 100 con 2 decimales
	 * HALF_UP. FIXED: el menor entre el valor y el precio.
	 */
	public static BigDecimal amountFor(Promotion promotion, BigDecimal price) {
		BigDecimal base = price == null ? BigDecimal.ZERO : price;
		BigDecimal raw = promotion.getDiscountType() == DiscountType.PERCENT
				? base.multiply(promotion.getDiscountValue()).divide(HUNDRED, 2, RoundingMode.HALF_UP)
				: promotion.getDiscountValue();
		BigDecimal capped = raw.min(base).setScale(2, RoundingMode.HALF_UP);
		return capped.signum() <= 0 ? BigDecimal.ZERO : capped;
	}

	/**
	 * La mejor promocion aplicable: mayor descuento y, en empate, la de menor id. No se acumulan.
	 */
	public static Optional<Applied> best(Collection<Promotion> candidates, ServiceOffering service,
			OffsetDateTime startsAt, ZoneId zone) {
		if (candidates == null || candidates.isEmpty()) {
			return Optional.empty();
		}
		return candidates.stream()
				.filter(promotion -> applies(promotion, service, startsAt, zone))
				.map(promotion -> new Applied(promotion, amountFor(promotion, service.getPrice())))
				.filter(applied -> applied.amount().signum() > 0)
				.min(Comparator.<Applied, BigDecimal>comparing(Applied::amount).reversed()
						.thenComparing(applied -> applied.promotion().getId()));
	}
}
