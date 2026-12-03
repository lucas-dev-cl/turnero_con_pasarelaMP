package com.lucasdev.turnero.service.appointment;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.lucasdev.turnero.service.settings.SettingsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.setting.BusinessSettings;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.domain.barber.TimeOff;
import com.lucasdev.turnero.domain.barber.WorkingHours;
import com.lucasdev.turnero.dto.appointment.AvailabilityResponse;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.barber.BarberRepository;
import com.lucasdev.turnero.repo.barber.BarberServiceRepository;
import com.lucasdev.turnero.repo.barber.ServiceRepository;
import com.lucasdev.turnero.repo.barber.TimeOffRepository;
import com.lucasdev.turnero.repo.barber.WorkingHoursRepository;

@Service
public class AvailabilityService {

	public static final int MAX_RANGE_DAYS = 7;

	private final ServiceRepository services;
	private final BarberRepository barbers;
	private final BarberServiceRepository assignments;
	private final WorkingHoursRepository workingHours;
	private final AppointmentRepository appointments;
	private final TimeOffRepository timeOffs;
	private final SettingsService settingsService;
	private final SlotValidationService slotValidation;
	private final ZoneId zone;

	public AvailabilityService(ServiceRepository services, BarberRepository barbers,
			BarberServiceRepository assignments, WorkingHoursRepository workingHours,
			AppointmentRepository appointments, TimeOffRepository timeOffs, SettingsService settingsService,
			SlotValidationService slotValidation,
			@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone) {
		this.services = services;
		this.barbers = barbers;
		this.assignments = assignments;
		this.workingHours = workingHours;
		this.appointments = appointments;
		this.timeOffs = timeOffs;
		this.settingsService = settingsService;
		this.slotValidation = slotValidation;
		this.zone = ZoneId.of(timeZone);
	}

	/**
	 * Validamos rangos de fechas de la disponibilidad
	 *
	 * @param from
	 * @param to
	 */
	public static void validateRange(LocalDate from, LocalDate to) {
		if (from == null || to == null) {
			throw ApiException.badRequest("INVALID_DATE_RANGE", "Las fechas from y to son obligatorias");
		}
		if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) >= MAX_RANGE_DAYS) {
			throw ApiException.badRequest("INVALID_DATE_RANGE", "El rango debe abarcar entre 1 y 7 dias");
		}
	}

	/**
	 * Verificamos la disponibilidad de la cita, verificando los servicios activos
	 * Los barberos que realizan el servicio, si el horario de la cita no está siendo solapado
	 * Y siempre y cuando sea en el horario laboral del barbero
	 *
	 * @param serviceId ID del servicio pedido
	 * @param from Fecha de cuando empieza la cita
	 * @param to Fecha de finalización de la cita
	 * @param barberId ID del barbero
	 * @param excludeAppointmentId
	 * @return
	 */
	@Transactional(readOnly = true)
	public AvailabilityResponse availability(Long serviceId, LocalDate from, LocalDate to, Long barberId,
			Long excludeAppointmentId, Long comercioId) {
		validateRange(from, to);

		// Buscamos servicio activo por ID
		ServiceOffering service = services.findActive(serviceId, comercioId)
				.orElseThrow(() -> ApiException.notFound("SERVICE_NOT_AVAILABLE", "El servicio no esta disponible"));

		// Obtenemos la configuración del comercio dueño del servicio pedido
		BusinessSettings settings = settingsService.current(comercioId);

		// Obtenemos la lista de barberos que realizan este servicio
		List<Barber> barberList = slotValidation.resolveBarbers(service, barberId);

		// Obtenemos la lista de IDs de los barberos
		List<Long> barberIds = barberList.stream().map(Barber::getId).toList();

		// Obtenemos el día, empiezo y finalización del rango de disponibilidad
		OffsetDateTime rangeStart = slotValidation.startOfDay(from);
		OffsetDateTime rangeEnd = slotValidation.startOfDay(to.plusDays(1));

		// Obtenemos las citas con un horario que ocupan nuestro rango
		List<Appointment> busy = barberIds.isEmpty()
				? List.of()
				: appointments.findOverlapping(barberIds, rangeStart, rangeEnd, excludeAppointmentId);

		// Obtenemos los días que los barberos no puede atender (franco o alguna emergencia)
		List<TimeOff> blocked = barberIds.isEmpty()
				? List.of()
				: timeOffs.findOverlapping(barberIds, rangeStart, rangeEnd);

		// Obtenemos las horas de trabajo del los barberos
		Map<Long, List<WorkingHours>> hoursByBarber = barberIds.isEmpty()
				? Map.of()
				: workingHours.findByBarberIdIn(barberIds).stream()
						.collect(Collectors.groupingBy(item -> item.getBarber().getId()));

		// Instante más temprano para realizar una cita, (si son las 10, y getMinNoticeMin es de 60, entonces hay 1 hora de anticipación, lo que esté antes no se puede reservar)
		OffsetDateTime earliest = OffsetDateTime.now(zone).plusMinutes(settings.getMinNoticeMin());
		// Último dia de calendario en el que un cliente puede reservar una cita, lo que esté después del horario no se va a poder reservar
		LocalDate lastBookableDay = LocalDate.now(zone).plusDays(settings.getMaxDaysAhead());
		// Duración del servicio elegido
		int durationMin = service.getDurationMin();
		// Salto de horarios candidatos en minutos (por ej: cada 15 o 30 minutos)
		int intervalMin = settings.getSlotIntervalMin();

		// Lista de dias con sus slots (baberid, barbername, start, end)
		List<AvailabilityResponse.Day> days = new ArrayList<>();

		for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
			List<AvailabilityResponse.Slot> slots = new ArrayList<>();

			// Si la fecha de la cita no empieza después del horario límite para reservar una cita
			if (!date.isAfter(lastBookableDay)) {
				// Obtiene el número de día de la semana (1 = lunes ... 7 = domingo)
				int weekday = date.getDayOfWeek().getValue();

				// Pasamos por cada barbero de la lista de barberos que ofrecen el servicio elegido
				for (Barber barber : barberList) {

					// Obtenemos el horario de trabajo de cada barbero
					for (WorkingHours hours : hoursByBarber.getOrDefault(barber.getId(), List.of())) {
						// Si esa franja no corresponde al día de la semana de 'date', pasa a la siguiente
						if (!Integer.valueOf(weekday).equals(hours.getWeekday())) {
							continue;
						}

						// Empieza el cursor al inicio del horario laboral de esa franja
						LocalTime cursor = hours.getStartTime();

						// Avanza mientras el servicio completo (cursor + durationMin) termine a tiempo o antes del fin de jornada
						while (!cursor.plusMinutes(durationMin).isAfter(hours.getEndTime())) {
							// Arma el inicio y el fin exactos del turno candidato con zona horaria
							OffsetDateTime slotStart = date.atTime(cursor).atZone(zone).toOffsetDateTime();
							OffsetDateTime slotEnd = slotStart.plusMinutes(durationMin);

							// Si cumple anticipación mínima y no está ocupado ni bloqueado, guarda el turno disponible
							if (!slotStart.isBefore(earliest)
									&& !isBusy(busy, barber.getId(), slotStart, slotEnd)
									&& !isBlocked(blocked, barber.getId(), slotStart, slotEnd)) {
								slots.add(new AvailabilityResponse.Slot(barber.getId(), barber.getName(), slotStart,
										slotEnd));
							}

							// Salta al siguiente horario candidato según el intervalo configurado
							cursor = cursor.plusMinutes(intervalMin);
						}
					}
				}
			}

			// Ordena los turnos del día por hora de inicio y luego por ID de barbero
			slots.sort(Comparator.comparing(AvailabilityResponse.Slot::start)
					.thenComparing(AvailabilityResponse.Slot::barberId));

			// Agrega el día (con sus turnos encontrados, o vacía si no había / excedía lastBookableDay)
			days.add(new AvailabilityResponse.Day(date, slots));
		}

		// Devuelve la respuesta completa de disponibilidad
		return new AvailabilityResponse(service.getId(), from, to, intervalMin, days);
	}


	/**
	 * Indica si un barbero tiene al menos un turno ocupado que se superponga
	 * con el intervalo {@code [start, end)}.
	 *
	 * @param busy     lista de turnos ocupados previamente consultados en el rango general
	 * @param barberId identificador del barbero a verificar
	 * @param start    inicio inclusivo del intervalo candidato
	 * @param end      fin exclusivo del intervalo candidato
	 * @return {@code true} si existe un turno del barbero que cruza el intervalo;
	 *         {@code false} en caso contrario
	 */
	private boolean isBusy(List<Appointment> busy, Long barberId, OffsetDateTime start, OffsetDateTime end) {
		return busy.stream().anyMatch(appointment -> appointment.getBarber().getId().equals(barberId)
				&& appointment.getStartsAt().isBefore(end) && start.isBefore(appointment.getEndsAt()));
	}

	/**
	 * Indica si un barbero tiene un bloqueo o ausencia ({@link TimeOff}) que se
	 * superponga con el intervalo {@code [start, end)}. También considera bloqueos
	 * sin barbero asociado ({@code off.getBarber() == null}), por ejemplo cierres generales.
	 *
	 * @param blocked  lista de bloqueos o ausencias previamente consultados en el rango general
	 * @param barberId identificador del barbero a verificar
	 * @param start    inicio inclusivo del intervalo candidato
	 * @param end      fin exclusivo del intervalo candidato
	 * @return {@code true} si el intervalo se cruza con un bloqueo aplicable al barbero;
	 *         {@code false} en caso contrario
	 */
	private boolean isBlocked(List<TimeOff> blocked, Long barberId, OffsetDateTime start, OffsetDateTime end) {
		return blocked.stream()
				.anyMatch(off -> (off.getBarber() == null || off.getBarber().getId().equals(barberId))
						&& off.getStartsAt().isBefore(end) && start.isBefore(off.getEndsAt()));
	}

}
