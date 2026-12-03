package com.lucasdev.turnero.web.publicWeb;

import java.time.LocalDate;

import com.lucasdev.turnero.service.customer.CatalogService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import com.lucasdev.turnero.dto.appointment.AvailabilityResponse;
import com.lucasdev.turnero.service.appointment.AvailabilityService;

/**
 * Controlador para consulta de disponibilidad de horarios desde el frontend público.
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>GET /availability - Consultar horarios disponibles para un servicio en un rango de fechas</li>
 * </ul>
 * 
 * <p>Parámetros:</p>
 * <ul>
 *   <li>serviceId - ID del servicio deseado (obligatorio)</li>
 *   <li>from - Fecha de inicio del rango (obligatorio)</li>
 *   <li>to - Fecha de fin del rango (obligatorio, máximo 7 días)</li>
 *   <li>barberId - ID del barbero específico (opcional)</li>
 * </ul>
 * 
 * <p>Este controlador es público (no requiere autenticación JWT).</p>
 */
@RestController
@RequestMapping("/api/v1/{slug}")
public class PublicAvailabilityController {

	private final AvailabilityService availability;
	private final CatalogService catalogService;

	public PublicAvailabilityController(AvailabilityService availability, CatalogService catalogService) {
		this.availability = availability;
		this.catalogService = catalogService;
	}

	@GetMapping("/availability")
	public AvailabilityResponse availability(
			@PathVariable String slug,
			@RequestParam Long serviceId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(required = false) Long barberId) {
		Long comercioId = catalogService.requireBySlug(slug).getId();
		return availability.availability(serviceId, from, to, barberId, null, comercioId);
	}
}
