package com.lucasdev.turnero.service.payout;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.payout.BarberPayout;
import com.lucasdev.turnero.dto.PageResponse;
import com.lucasdev.turnero.dto.payout.PayoutAppointmentResponse;
import com.lucasdev.turnero.dto.payout.PayoutDetailResponse;
import com.lucasdev.turnero.dto.payout.PayoutResponse;
import com.lucasdev.turnero.dto.payout.PendingPayoutResponse;
import com.lucasdev.turnero.dto.payout.SettlePayoutRequest;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.barber.BarberRepository;
import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import com.lucasdev.turnero.repo.payout.BarberPayoutRepository;
import com.lucasdev.turnero.specification.PayoutSpecifications;

/**
 * Liquidaciones al barbero: cuanto se le debe, que turnos lo componen y el
 * historial de pagos.
 *
 * <p>En este dominio el turno atendido y cobrado es {@code CONFIRMED}
 * ({@code COMPLETED} es el reservado sin atender), y es el que genera comision.
 * Por eso "pendiente de liquidar" = CONFIRMED con {@code payoutId} nulo.</p>
 *
 * <p>Todos los metodos reciben el comercio ya resuelto desde el JWT y filtran
 * por el: no se acepta un comercio enviado por el cliente.</p>
 */
@Service
public class PayoutService {

	private static final BigDecimal HUNDRED = new BigDecimal("100");

	/** Cota superior cuando no se pide "hasta": incluye cualquier turno pendiente. */
	private static final LocalDate SIN_LIMITE = LocalDate.of(9999, 12, 31);

	private final AppointmentRepository appointments;
	private final BarberPayoutRepository payouts;
	private final BarberRepository barbers;
	private final ComercioRepository comercios;
	private final ZoneId zone;

	public PayoutService(AppointmentRepository appointments, BarberPayoutRepository payouts,
			BarberRepository barbers, ComercioRepository comercios,
			@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone) {
		this.appointments = appointments;
		this.payouts = payouts;
		this.barbers = barbers;
		this.comercios = comercios;
		this.zone = ZoneId.of(timeZone);
	}

	/** Resumen de lo adeudado por barbero, en una sola consulta agrupada. */
	@Transactional(readOnly = true)
	public List<PendingPayoutResponse> pendingSummary(Long comercioId) {
		// La suma en numeric arrastra escala; el resumen se muestra en centavos.
		return appointments.findPendingPayouts(comercioId).stream()
				.map(row -> new PendingPayoutResponse(row.barberId(), row.barberName(),
						row.appointmentsCount(), row.totalAmount().setScale(2, RoundingMode.HALF_UP)))
				.toList();
	}

	/** Turnos pendientes de un barbero, con el monto que le corresponde a cada uno. */
	@Transactional(readOnly = true)
	public List<PayoutAppointmentResponse> pendingDetail(Long comercioId, Long barberId, LocalDate hasta) {
		requireBarber(comercioId, barberId);
		return appointments.findPendingForPayout(comercioId, barberId, upperBound(hasta))
				.stream().map(this::toItem).toList();
	}

	/**
	 * Liquida los turnos pendientes del barbero en una sola transaccion.
	 *
	 * <p>Los turnos se bloquean con {@code FOR UPDATE}: si el dueno hace doble
	 * clic, la segunda liquidacion espera y encuentra los turnos ya tomados, asi
	 * que no se pagan dos veces.</p>
	 *
	 * @param request barbero, fecha limite opcional, medio y nota
	 * @param comercioId comercio del JWT
	 * @return la liquidacion creada
	 */
	@Transactional
	public PayoutResponse settle(SettlePayoutRequest request, Long comercioId) {
		Barber barber = requireBarber(comercioId, request.barberId());
		List<Appointment> pending = appointments.findPendingForPayoutForUpdate(comercioId, barber.getId(),
				upperBound(request.hasta()));
		if (pending.isEmpty()) {
			throw ApiException.conflict("NO_PENDING_APPOINTMENTS",
					"No hay turnos pendientes de liquidar para " + barber.getName());
		}

		// Foto del monto: se suma la comision ya copiada en cada turno.
		BigDecimal total = pending.stream()
				.map(this::barberAmount)
				.reduce(BigDecimal.ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);

		LocalDate periodFrom = pending.stream()
				.map(a -> a.getStartsAt().atZoneSameInstant(zone).toLocalDate())
				.min(LocalDate::compareTo)
				.orElseThrow();
		LocalDate periodTo = request.hasta() != null
				? request.hasta()
				: pending.stream()
						.map(a -> a.getEndsAt().atZoneSameInstant(zone).toLocalDate())
						.max(LocalDate::compareTo)
						.orElse(periodFrom);

		BarberPayout payout = new BarberPayout();
		payout.setComercio(comercios.getReferenceById(comercioId));
		payout.setBarber(barber);
		payout.setPeriodFrom(periodFrom);
		payout.setPeriodTo(periodTo.isBefore(periodFrom) ? periodFrom : periodTo);
		payout.setAppointmentsCount(pending.size());
		payout.setTotalAmount(total);
		payout.setMethod(request.method());
		payout.setNotes(normalizeNotes(request.notes()));
		payout.setPaidAt(OffsetDateTime.now(zone));
		payouts.save(payout);

		pending.forEach(appointment -> appointment.setPayoutId(payout.getId()));
		return toResponse(payout);
	}

	/** Historial paginado, filtrable por barbero. */
	@Transactional(readOnly = true)
	public PageResponse<PayoutResponse> search(Long comercioId, Long barberId, Pageable pageable) {
		Page<BarberPayout> page = payouts.findAll(PayoutSpecifications.withFilters(comercioId, barberId),
				pageable);
		return PageResponse.from(page.map(this::toResponse));
	}

	/** Detalle de una liquidacion con los turnos que pago. */
	@Transactional(readOnly = true)
	public PayoutDetailResponse get(Long comercioId, Long payoutId) {
		BarberPayout payout = requirePayout(comercioId, payoutId);
		List<PayoutAppointmentResponse> items = appointments.findAllByPayoutId(payoutId)
				.stream().map(this::toItem).toList();
		return new PayoutDetailResponse(toResponse(payout), items);
	}

	/**
	 * Anula una liquidacion hecha por error: los turnos vuelven a quedar
	 * pendientes y la liquidacion desaparece del historial.
	 */
	@Transactional
	public void voidPayout(Long comercioId, Long payoutId) {
		BarberPayout payout = requirePayout(comercioId, payoutId);
		appointments.clearPayout(payoutId);
		payouts.delete(payout);
	}

	// ---------------------------------------------------------------- interno

	private Barber requireBarber(Long comercioId, Long barberId) {
		return barbers.findByIdAndComercioId(barberId, comercioId)
				.orElseThrow(() -> ApiException.notFound("BARBER_NOT_FOUND",
						"El barbero no existe en este comercio"));
	}

	private BarberPayout requirePayout(Long comercioId, Long payoutId) {
		return payouts.findByIdAndComercioId(payoutId, comercioId)
				.orElseThrow(() -> ApiException.notFound("PAYOUT_NOT_FOUND",
						"La liquidacion no existe"));
	}

	/**
	 * Limite exclusivo: {@code hasta} incluye todo ese dia en la zona del comercio.
	 * Sin fecha se usa una cota lejana en vez de null: un parametro nulo en
	 * {@code :to is null} deja a Postgres sin tipo para el placeholder.
	 */
	private OffsetDateTime upperBound(LocalDate hasta) {
		LocalDate limite = hasta == null ? SIN_LIMITE : hasta;
		return limite.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
	}

	/** Comision del barbero sobre el neto del turno (precio menos descuento). */
	private BigDecimal barberAmount(Appointment appointment) {
		BigDecimal net = appointment.getPrice()
				.subtract(appointment.getDiscountAmount() == null
						? BigDecimal.ZERO
						: appointment.getDiscountAmount())
				.max(BigDecimal.ZERO);
		BigDecimal pct = appointment.getCommissionPct() == null
				? BigDecimal.ZERO
				: appointment.getCommissionPct();
		return net.multiply(pct).divide(HUNDRED, 2, RoundingMode.HALF_UP);
	}

	private PayoutAppointmentResponse toItem(Appointment appointment) {
		return new PayoutAppointmentResponse(
				appointment.getId(),
				appointment.getStartsAt(),
				appointment.getEndsAt(),
				appointment.getService().getName(),
				appointment.getCustomer().getName(),
				appointment.getPrice(),
				appointment.getDiscountAmount(),
				appointment.getCommissionPct(),
				barberAmount(appointment));
	}

	private PayoutResponse toResponse(BarberPayout payout) {
		return new PayoutResponse(
				payout.getId(),
				payout.getBarber().getId(),
				payout.getBarber().getName(),
				payout.getPeriodFrom(),
				payout.getPeriodTo(),
				payout.getAppointmentsCount(),
				payout.getTotalAmount(),
				payout.getMethod(),
				payout.getNotes(),
				payout.getPaidAt());
	}

	private String normalizeNotes(String notes) {
		if (notes == null || notes.isBlank()) {
			return null;
		}
		return notes.trim();
	}
}
