package com.lucasdev.turnero.web.appointment;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import com.lucasdev.turnero.web.Pageables;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.domain.appointment.AppointmentStatus;
import com.lucasdev.turnero.dto.appointment.AdminAppointmentResponse;
import com.lucasdev.turnero.dto.appointment.AvailabilityResponse;
import com.lucasdev.turnero.dto.appointment.ChangeStatusRequest;
import com.lucasdev.turnero.dto.appointment.CreateAppointmentRequest;
import com.lucasdev.turnero.dto.barber.BarberEarningsResponse;
import com.lucasdev.turnero.dto.promotion.ManualDiscountRequest;
import com.lucasdev.turnero.dto.PageResponse;
import com.lucasdev.turnero.dto.appointment.RescheduleRequest;
import com.lucasdev.turnero.dto.week.WeekAgendaResponse;
import com.lucasdev.turnero.service.appointment.AppointmentService;
import com.lucasdev.turnero.service.appointment.AvailabilityService;

import jakarta.validation.Valid;

/**
 * Controlador para la gestión de citas desde el panel de administración.
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>GET /appointments/week - Agenda semanal de un barbero</li>
 *   <li>GET /appointments - Búsqueda de citas con filtros (fecha, barbero, estado, cliente)</li>
 *   <li>GET /appointments/{id} - Obtener detalle de una cita</li>
 *   <li>GET /availability - Consultar disponibilidad de horarios</li>
 *   <li>POST /appointments - Crear cita manualmente (sin restricciones de ventana)</li>
 *   <li>PATCH /appointments/{id}/status - Cambiar estado de cita (confirmar, completar, no-show)</li>
 *   <li>PUT /appointments/{id}/schedule - Reprogramar cita (sin restricciones de ventana)</li>
 * </ul>
 * 
 * <p>Este controlador está protegido por autenticación JWT (requiere token de admin).</p>
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminAppointmentController {

	private final AppointmentService appointments;
	private final AvailabilityService availability;

	public AdminAppointmentController(AppointmentService appointments, AvailabilityService availability) {
		this.appointments = appointments;
		this.availability = availability;
	}

	@GetMapping("/appointments/week")
	public WeekAgendaResponse week(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) Long barberId) {
		return appointments.week(from, barberId);
	}

	@GetMapping("/appointments")
	public PageResponse<AdminAppointmentResponse> search(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) Long barberId,
			@RequestParam(required = false) AppointmentStatus status,
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") Integer page,
			@RequestParam(defaultValue = "20") Integer size,
			@RequestParam(required = false) String sort) {
		Pageable pageable = Pageables.of(page, size, sort, "startsAt,desc");
		return appointments.search(from, to, barberId, status, q, pageable);
	}

	@GetMapping("/appointments/{id}")
	public AdminAppointmentResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		return appointments.get(id, jwt.getClaim("comercioId"));
	}

	@GetMapping("/availability")
	public AvailabilityResponse availability(
			@RequestParam Long serviceId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) Long barberId,
			@RequestParam(required = false) Long excludeAppointmentId,
			@AuthenticationPrincipal Jwt jwt) {
		return availability.availability(serviceId, from, to, barberId, excludeAppointmentId, jwt.getClaim("comercioId"));
	}

	@PostMapping("/appointments")
	public ResponseEntity<AdminAppointmentResponse> create(@Valid @RequestBody CreateAppointmentRequest request, @AuthenticationPrincipal Jwt jwt) {
		AdminAppointmentResponse created = appointments.createAdmin(request, jwt.getClaim("comercioId"));
		return ResponseEntity.created(URI.create("/api/v1/admin/appointments/" + created.id())).body(created);
	}

	@PatchMapping("/appointments/{id}/status")
	public AdminAppointmentResponse changeStatus(@PathVariable Long id,
			@Valid @RequestBody ChangeStatusRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return appointments.changeStatus(id, request, jwt.getClaim("comercioId"));
	}

	@PutMapping("/appointments/{id}/schedule")
	public AdminAppointmentResponse schedule(@PathVariable Long id, @Valid @RequestBody RescheduleRequest request, @AuthenticationPrincipal Jwt jwt) {
		return appointments.schedule(id, request, jwt.getClaim("comercioId"));
	}

	@PutMapping("/appointments/{id}/discount")
	public AdminAppointmentResponse applyDiscount(@PathVariable Long id,
			@Valid @RequestBody ManualDiscountRequest request) {
		return appointments.applyDiscount(id, request);
	}

	@DeleteMapping("/appointments/{id}/discount")
	public AdminAppointmentResponse clearDiscount(@PathVariable Long id) {
		return appointments.clearDiscount(id);
	}

	@GetMapping("/earnings")
	public List<BarberEarningsResponse> earnings(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		return appointments.earnings(from, to);
	}
}
