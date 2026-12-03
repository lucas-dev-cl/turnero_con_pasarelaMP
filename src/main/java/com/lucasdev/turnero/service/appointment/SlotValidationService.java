package com.lucasdev.turnero.service.appointment;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.domain.barber.TimeOff;
import com.lucasdev.turnero.domain.barber.WorkingHours;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.barber.BarberRepository;
import com.lucasdev.turnero.repo.barber.BarberServiceRepository;
import com.lucasdev.turnero.repo.barber.TimeOffRepository;
import com.lucasdev.turnero.repo.barber.WorkingHoursRepository;

/**
 * Servicio de utilidad para validación de horarios y disponibilidad de slots.
 * 
 * <p>Contiene la lógica compartida entre AppointmentService y AvailabilityService
 * para verificar:</p>
 * <ul>
 *   <li>Si un horario está dentro de la jornada laboral del barbero</li>
 *   <li>Si un horario está bloqueado por ausencias/francos</li>
 *   <li>Si un horario está ocupado por otra cita</li>
 *   <li>Conversión de fechas a la zona horaria configurada</li>
 * </ul>
 */
@Service
public class SlotValidationService {

	private final WorkingHoursRepository workingHours;
	private final TimeOffRepository timeOffs;
	private final BarberRepository barbers;
	private final BarberServiceRepository assignments;
	private final AppointmentRepository appointments;
	private final ZoneId zone;

	public SlotValidationService(WorkingHoursRepository workingHours, TimeOffRepository timeOffs,
			BarberRepository barbers, BarberServiceRepository assignments, AppointmentRepository appointments,
			@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone) {
		this.workingHours = workingHours;
		this.timeOffs = timeOffs;
		this.barbers = barbers;
		this.assignments = assignments;
		this.appointments = appointments;
		this.zone = ZoneId.of(timeZone);
	}

	/**
	 * Verifica si un horario está dentro de la jornada laboral del barbero.
	 * 
	 * <p>Valida que:</p>
	 * <ul>
	 *   <li>El horario no tenga segundos o nanosegundos (solo minutos exactos)</li>
	 *   <li>El día de la semana coincida con alguna franja laboral</li>
	 *   <li>El horario esté dentro de los límites de la franja</li>
	 *   <li>El inicio del turno esté alineado con el intervalo configurado</li>
	 * </ul>
	 * 
	 * @param barberId ID del barbero
	 * @param startsAt Inicio del turno candidato
	 * @param durationMin Duración del servicio en minutos
	 * @param intervalMin Intervalo de slots en minutos
	 * @return true si el horario es válido según la jornada laboral
	 */
	public boolean fitsWorkingHours(Long barberId, OffsetDateTime startsAt, int durationMin, int intervalMin) {
		LocalTime localStart = startsAt.toLocalTime();
		if (localStart.getSecond() != 0 || localStart.getNano() != 0) {
			return false;
		}

		LocalTime localEnd = localStart.plusMinutes(durationMin);
		int weekday = startsAt.getDayOfWeek().getValue();

		for (WorkingHours hours : workingHours.findByBarberId(barberId)) {
			if (!Integer.valueOf(weekday).equals(hours.getWeekday())) {
				continue;
			}
			if (localStart.isBefore(hours.getStartTime()) || localEnd.isAfter(hours.getEndTime())) {
				continue;
			}
			long offset = Duration.between(hours.getStartTime(), localStart).toMinutes();
			if (offset % intervalMin == 0) {
				return true;
			}
		}

		return false;
	}

	/**
	 * Verifica si un barbero tiene bloqueos o ausencias que se superpongan con el rango.
	 * 
	 * <p>También considera bloqueos sin barbero asociado (cierres generales del negocio).</p>
	 * 
	 * @param barberId ID del barbero
	 * @param start Inicio del rango a verificar
	 * @param end Fin del rango a verificar
	 * @return true si existe algún bloqueo que impida el horario
	 */
	public boolean isBlocked(Long barberId, OffsetDateTime start, OffsetDateTime end) {
		List<TimeOff> overlaps = timeOffs.findOverlapping(List.of(barberId), start, end);
		return !overlaps.isEmpty();
	}

	/**
	 * Verifica si un horario está ocupado por otra cita del barbero.
	 * 
	 * @param barberId ID del barbero
	 * @param start Inicio del rango a verificar
	 * @param end Fin del rango a verificar
	 * @param excludeAppointmentId ID de cita a excluir (para reprogramaciones)
	 * @return true si el horario ya está reservado
	 */
	public boolean isBusy(Long barberId, OffsetDateTime start, OffsetDateTime end, Long excludeAppointmentId) {
		return !appointments.findOverlapping(List.of(barberId), start, end, excludeAppointmentId).isEmpty();
	}

	/**
	 * Verifica si un horario está ocupado por otra cita del cliente.
	 * 
	 * @param customerId ID del cliente
	 * @param start Inicio del rango a verificar
	 * @param end Fin del rango a verificar
	 * @param excludeAppointmentId ID de cita a excluir (para reprogramaciones)
	 * @return true si el cliente ya tiene un turno en ese horario
	 */
	public boolean isCustomerBusy(Long customerId, OffsetDateTime start, OffsetDateTime end, Long excludeAppointmentId) {
		return !appointments.findCustomerOverlapping(customerId, start, end, excludeAppointmentId).isEmpty();
	}

	/**
	 * Obtiene los barberos que realizan un servicio específico.
	 * 
	 * <p>Si barberId es null, retorna todos los barberos activos para el servicio.
	 * Si barberId está especificado, valida que ese barbero realice el servicio.</p>
	 * 
	 * @param service Servicio a verificar
	 * @param barberId ID específico de barbero (opcional)
	 * @return Lista de barberos disponibles para el servicio
	 */
	public List<Barber> resolveBarbers(ServiceOffering service, Long barberId) {
		Long comercioId = service.getComercio().getId();

		if (barberId == null) {
			return assignments.findActiveBarbersForService(service.getId());
		}

		Barber barber = barbers.findByIdAndComercioId(barberId, comercioId)
				.filter(Barber::isActive)
				.orElseThrow(() -> ApiException.notFound("BARBER_NOT_AVAILABLE", "El barbero no esta disponible"));

		if (!assignments.existsActiveAssignment(barber.getId(), service.getId())) {
			throw ApiException.notFound("BARBER_NOT_AVAILABLE", "El barbero no realiza ese servicio");
		}

		return List.of(barber);
	}

	/**
	 * Calcula el inicio del día en la zona horaria configurada.
	 * 
	 * @param date Fecha calendario sin hora
	 * @return Instante de comienzo del día con su desplazamiento horario
	 */
	public OffsetDateTime startOfDay(LocalDate date) {
		return date.atStartOfDay(zone).toOffsetDateTime();
	}

	/**
	 * Convierte un OffsetDateTime a la zona horaria configurada.
	 * 
	 * @param instant Instante a normalizar
	 * @return Instante convertido a la zona horaria de la aplicación
	 */
	public OffsetDateTime normalize(OffsetDateTime instant) {
		return instant.atZoneSameInstant(zone).toOffsetDateTime();
	}
}
