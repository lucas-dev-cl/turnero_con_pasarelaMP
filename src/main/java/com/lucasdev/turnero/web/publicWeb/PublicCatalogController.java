package com.lucasdev.turnero.web.publicWeb;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.lucasdev.turnero.dto.barber.BarberResponse;
import com.lucasdev.turnero.dto.settings.BookingRulesResponse;
import com.lucasdev.turnero.dto.service.ServiceResponse;
import com.lucasdev.turnero.service.customer.CatalogService;
import com.lucasdev.turnero.service.settings.SettingsService;

/**
 * Controlador para el catálogo público de servicios y barberos.
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>GET /services - Listar servicios activos (nombre, duración, precio)</li>
 *   <li>GET /barbers - Listar barberos activos (opcionalmente filtrar por servicio)</li>
 *   <li>GET /booking-rules - Obtener reglas de reserva (intervalo, anticipación, días máximos)</li>
 * </ul>
 * 
 * <p>Este controlador es público (no requiere autenticación JWT).</p>
 */
@RestController
@RequestMapping("/api/v1/{slug}")
public class PublicCatalogController {

	private final CatalogService catalog;
	private final SettingsService settings;

	public PublicCatalogController(CatalogService catalog, SettingsService settings) {
		this.catalog = catalog;
		this.settings = settings;
	}

	@GetMapping("/services")
	public List<ServiceResponse> services(@PathVariable String slug) {
		return catalog.publicServices(slug);
	}

	@GetMapping("/barbers")
	public List<BarberResponse> barbers(@PathVariable String slug,
										@RequestParam(required = false) Long serviceId) {
		return catalog.publicBarbers(slug, serviceId);
	}

	@GetMapping("/booking-rules")
	public BookingRulesResponse bookingRules(@PathVariable String slug) {
		return settings.bookingRules(slug);
	}
}
