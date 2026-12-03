package com.lucasdev.turnero.web.admin;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.dto.appointment.ActiveRequest;
import com.lucasdev.turnero.dto.barber.AdminBarberResponse;
import com.lucasdev.turnero.dto.service.AdminServiceResponse;
import com.lucasdev.turnero.dto.barber.BarberRequest;
import com.lucasdev.turnero.dto.service.ServiceRequest;
import com.lucasdev.turnero.dto.workingHours.WorkingHoursRequest;
import com.lucasdev.turnero.dto.workingHours.WorkingHoursResponse;
import com.lucasdev.turnero.service.customer.CatalogService;

import jakarta.validation.Valid;

/**
 * Controlador para la gestión del catálogo desde el panel de administración.
 * 
 * <p>Maneja servicios y barberos:</p>
 * <ul>
 *   <li><b>Servicios:</b> CRUD completo (crear, editar, activar/desactivar)</li>
 *   <li><b>Barberos:</b> CRUD completo + asignación de servicios + horarios de trabajo</li>
 * </ul>
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>GET /services - Listar todos los servicios</li>
 *   <li>POST /services - Crear nuevo servicio</li>
 *   <li>PUT /services/{id} - Editar servicio</li>
 *   <li>PATCH /services/{id}/active - Activar/desactivar servicio</li>
 *   <li>GET /barbers - Listar todos los barberos con sus asignaciones</li>
 *   <li>POST /barbers - Crear nuevo barbero</li>
 *   <li>PUT /barbers/{id} - Editar barbero y sus asignaciones</li>
 *   <li>PATCH /barbers/{id}/active - Activar/desactivar barbero</li>
 *   <li>GET /barbers/{id}/working-hours - Obtener horarios de trabajo</li>
 *   <li>PUT /barbers/{id}/working-hours - Reemplazar horarios de trabajo</li>
 * </ul>
 * 
 * <p>Este controlador está protegido por autenticación JWT (requiere token de admin).</p>
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {

	private final CatalogService catalog;

	public AdminCatalogController(CatalogService catalog) {
		this.catalog = catalog;
	}

	// ---------------------------------------------------------------- servicios

	@GetMapping("/services")
	public List<AdminServiceResponse> services(@AuthenticationPrincipal Jwt jwt) {
		return catalog.adminServices(jwt.getClaim("comercioId"));
	}

	@PostMapping("/services")
	public ResponseEntity<AdminServiceResponse> createService(@Valid @RequestBody ServiceRequest request, @AuthenticationPrincipal Jwt jwt) {
		AdminServiceResponse created = catalog.createService(request, jwt.getClaim("comercioId"));
		return ResponseEntity.created(URI.create("/api/v1/admin/services/" + created.id())).body(created);
	}

	@PutMapping("/services/{id}")
	public AdminServiceResponse updateService(@PathVariable Long id, @Valid @RequestBody ServiceRequest request, @AuthenticationPrincipal Jwt jwt) {
		return catalog.updateService(id, request, jwt.getClaim("comercioId"));
	}

	@PatchMapping("/services/{id}/active")
	public AdminServiceResponse setServiceActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest request, @AuthenticationPrincipal Jwt jwt) {
		return catalog.setServiceActive(id, request, jwt.getClaim("comercioId"));
	}

	// ---------------------------------------------------------------- barberos

	@GetMapping("/barbers")
	public List<AdminBarberResponse> barbers(@AuthenticationPrincipal Jwt jwt) {
		return catalog.adminBarbers(jwt.getClaim("comercioId"));
	}

	@PostMapping("/barbers")
	public ResponseEntity<AdminBarberResponse> createBarber(@Valid @RequestBody BarberRequest request, @AuthenticationPrincipal Jwt jwt) {
		AdminBarberResponse created = catalog.createBarber(request, jwt.getClaim("comercioId"));
		return ResponseEntity.created(URI.create("/api/v1/admin/barbers/" + created.id())).body(created);
	}

	@PutMapping("/barbers/{id}")
	public AdminBarberResponse updateBarber(@PathVariable Long id, @Valid @RequestBody BarberRequest request, @AuthenticationPrincipal Jwt jwt) {
		return catalog.updateBarber(id, request, jwt.getClaim("comercioId"));
	}

	@PatchMapping("/barbers/{id}/active")
	public AdminBarberResponse setBarberActive(@PathVariable Long id, @Valid @RequestBody ActiveRequest request, @AuthenticationPrincipal Jwt jwt) {
		return catalog.setBarberActive(id, request, jwt.getClaim("comercioId"));
	}

	@GetMapping("/barbers/{id}/working-hours")
	public WorkingHoursResponse workingHours(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		return catalog.workingHours(id, jwt.getClaim("comercioId"));
	}

	@PutMapping("/barbers/{id}/working-hours")
	public WorkingHoursResponse replaceWorkingHours(@PathVariable Long id,
			@Valid @RequestBody WorkingHoursRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return catalog.replaceWorkingHours(id, request, jwt.getClaim("comercioId"));
	}
}
