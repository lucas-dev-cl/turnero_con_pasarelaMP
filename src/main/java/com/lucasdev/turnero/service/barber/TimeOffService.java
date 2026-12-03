package com.lucasdev.turnero.service.barber;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import com.lucasdev.turnero.service.customer.CatalogService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.barber.TimeOff;
import com.lucasdev.turnero.dto.timeoff.TimeOffRequest;
import com.lucasdev.turnero.dto.timeoff.TimeOffResponse;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.barber.BarberRepository;
import com.lucasdev.turnero.repo.barber.TimeOffRepository;

/**
 * Servicio de ausencias, permite crear, listar y eliminar ausencias
 */
@Service
public class TimeOffService {

	private final CatalogService catalogService;
	private final TimeOffRepository timeOffs;
	private final BarberRepository barbers;
	private final ZoneId zone;
	private final ComercioRepository comercio;

	public TimeOffService(TimeOffRepository timeOffs, BarberRepository barbers,
			@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone, CatalogService catalogService, ComercioRepository comercio) {
		this.timeOffs = timeOffs;
		this.barbers = barbers;
		this.zone = ZoneId.of(timeZone);
		this.catalogService = catalogService;
		this.comercio = comercio;
	}

	/**
	 * Listamos todas los tiempos libres de un barbero.
	 * Al ser un listado la transacción es sólo de lectura.
	 *
	 * @param from desde qué hora
	 * @param to hasta qué hora
	 * @param barberId barbero
	 * @return
	 */
	@Transactional(readOnly = true)
	public List<TimeOffResponse> list(LocalDate from, LocalDate to, Long barberId, Long comercioId) {
		if (from == null || to == null || from.isAfter(to)) {
			throw ApiException.badRequest("INVALID_DATE_RANGE", "Las fechas from y to son obligatorias");
		}
		if (barberId != null) {
			catalogService.requireBarber(barberId, comercioId); // 404 si el barbero no es de tu comercio
		}
		OffsetDateTime start = from.atStartOfDay(zone).toOffsetDateTime();
		OffsetDateTime end = to.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
		return timeOffs.findInRange(start, end, barberId, comercioId).stream()
				.map(this::toResponse)
				.toList();
	}

	/**
	 * Creamos una ausencia.
	 *
	 * @param request
	 * @return
	 */
	@Transactional
	public TimeOffResponse create(TimeOffRequest request, Long comercioId) {
		if (!request.endsAt().isAfter(request.startsAt())) {
			throw ApiException.badRequest("VALIDATION_FAILED", "La fecha de fin debe ser posterior a la de inicio");
		}
		Barber barber = null;
		if (request.barberId() != null) {
			barber = catalogService.requireBarber(request.barberId(), comercioId);
		}
		TimeOff timeOff = new TimeOff();
		timeOff.setComercio(comercio.getReferenceById(comercioId));
		timeOff.setBarber(barber);
		timeOff.setStartsAt(request.startsAt());
		timeOff.setEndsAt(request.endsAt());
		timeOff.setReason(request.reason());
		return toResponse(timeOffs.save(timeOff));
	}

	/**
	 * Eliminamos la ausencia de un barbero.
	 *
	 * @param id id de la ausencia
	 */
	@Transactional
	public void delete(Long id, Long comercioId) {
		if (timeOffs.deleteByIdAndComercioId(id, comercioId) == 0) {
			throw ApiException.notFound("TIME_OFF_NOT_FOUND", "La ausencia no existe");
		}
	}

	private TimeOffResponse toResponse(TimeOff timeOff) {
		Barber barber = timeOff.getBarber();
		return new TimeOffResponse(timeOff.getId(), barber == null ? null : barber.getId(),
				barber == null ? null : barber.getName(), timeOff.getStartsAt(), timeOff.getEndsAt(),
				timeOff.getReason());
	}
}
