package com.lucasdev.turnero.web.publicWeb;

import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.dto.appointment.AvailabilityResponse;
import com.lucasdev.turnero.dto.appointment.CreateAppointmentRequest;
import com.lucasdev.turnero.dto.appointment.PublicAppointmentResponse;
import com.lucasdev.turnero.dto.appointment.RescheduleRequest;
import com.lucasdev.turnero.service.appointment.AppointmentService;

import jakarta.validation.Valid;

/**
 * Controlador para la gestión de citas desde el frontend público.
 * 
 * <p>Los clientes usan estos endpoints para reservar, cancelar y reprogramar sus citas
 * usando un token de gestión (UUID) que reciben al crear la cita.</p>
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>POST /appointments - Crear nueva cita (con restricciones de ventana de reserva)</li>
 *   <li>GET /appointments/manage/{token} - Obtener detalle de una cita por su token</li>
 *   <li>GET /appointments/manage/{token}/availability - Consultar disponibilidad para reprogramar</li>
 *   <li>POST /appointments/manage/{token}/cancel - Cancelar cita (con restricciones de plazo)</li>
 *   <li>POST /appointments/manage/{token}/reschedule - Reprogramar cita (con restricciones de plazo)</li>
 * </ul>
 * 
 * <p>Este controlador es público (no requiere autenticación JWT).</p>
 */
@RestController
@RequestMapping("/api/v1")
public class PublicAppointmentController {

	private final AppointmentService appointments;

	public PublicAppointmentController(AppointmentService appointments) {
		this.appointments = appointments;
	}

	@PostMapping("/public/{slug}/appointments")
	public ResponseEntity<PublicAppointmentResponse> create(
			@PathVariable String slug,
			@Valid @RequestBody CreateAppointmentRequest request) {
		PublicAppointmentResponse created = appointments.createPublic(slug, request);
		URI location = URI.create("/api/v1/appointments/manage/" + created.manageToken());
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping("/appointments/manage/{token}")
	public PublicAppointmentResponse get(@PathVariable UUID token) {
		return appointments.findByToken(token);
	}

	@GetMapping("/appointments/manage/{token}/availability")
	public AvailabilityResponse availability(
			@PathVariable UUID token,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) Long barberId) {
		return appointments.availabilityForToken(token, from, to, barberId);
	}

	@PostMapping("/appointments/manage/{token}/cancel")
	public PublicAppointmentResponse cancel(@PathVariable UUID token) {
		return appointments.cancelByToken(token);
	}

	@PostMapping("/appointments/manage/{token}/reschedule")
	public PublicAppointmentResponse reschedule(@PathVariable UUID token,
			@Valid @RequestBody RescheduleRequest request) {
		return appointments.rescheduleByToken(token, request);
	}
}
