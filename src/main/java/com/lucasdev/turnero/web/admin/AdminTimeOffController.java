package com.lucasdev.turnero.web.admin;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.dto.timeoff.TimeOffRequest;
import com.lucasdev.turnero.dto.timeoff.TimeOffResponse;
import com.lucasdev.turnero.service.barber.TimeOffService;

import jakarta.validation.Valid;

/**
 * Controlador para la gestión de ausencias/francos desde el panel de administración.
 * 
 * <p>Permite registrar bloqueos de horarios para barberos individuales
 * o cierres generales del negocio (barbero = null).</p>
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>GET / - Listar ausencias en un rango de fechas (opcionalmente filtrar por barbero)</li>
 *   <li>POST / - Crear nueva ausencia/franco</li>
 *   <li>DELETE /{id} - Eliminar una ausencia</li>
 * </ul>
 * 
 * <p>Este controlador está protegido por autenticación JWT (requiere token de admin).</p>
 */
@RestController
@RequestMapping("/api/v1/admin/time-off")
public class AdminTimeOffController {

	private final TimeOffService timeOffService;

	public AdminTimeOffController(TimeOffService timeOffService) {
		this.timeOffService = timeOffService;
	}

	@GetMapping
	public List<TimeOffResponse> list(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) Long barberId,
			@AuthenticationPrincipal Jwt jwt) {
		return timeOffService.list(from, to, barberId, jwt.getClaim("comercioId"));
	}

	@PostMapping
	public ResponseEntity<TimeOffResponse> create(@Valid @RequestBody TimeOffRequest request, @AuthenticationPrincipal Jwt jwt) {
		TimeOffResponse created = timeOffService.create(request, jwt.getClaim("comercioId"));
		return ResponseEntity.created(URI.create("/api/v1/admin/time-off/" + created.id())).body(created);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		timeOffService.delete(id, jwt.getClaim("comercioId"));
		return ResponseEntity.noContent().build();
	}
}
