package com.lucasdev.turnero.web.admin;

import com.lucasdev.turnero.web.Pageables;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.dto.appointment.AdminAppointmentResponse;
import com.lucasdev.turnero.dto.customer.CustomerResponse;
import com.lucasdev.turnero.dto.PageResponse;
import com.lucasdev.turnero.service.appointment.AppointmentService;
import com.lucasdev.turnero.service.customer.CustomerService;

/**
 * Controlador para la gestión de clientes desde el panel de administración.
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>GET / - Buscar clientes por nombre o teléfono (paginado)</li>
 *   <li>GET /{id}/appointments - Obtener historial de citas de un cliente</li>
 * </ul>
 * 
 * <p>Este controlador está protegido por autenticación JWT (requiere token de admin).</p>
 */
@RestController
@RequestMapping("/api/v1/admin/customers")
public class AdminCustomerController {

	private final CustomerService customers;
	private final AppointmentService appointments;

	public AdminCustomerController(CustomerService customers, AppointmentService appointments) {
		this.customers = customers;
		this.appointments = appointments;
	}

	@GetMapping
	public PageResponse<CustomerResponse> search(
			@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") Integer page,
			@RequestParam(defaultValue = "20") Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal Jwt jwt) {
		Pageable pageable = Pageables.of(page, size, sort, "name,asc");
		return customers.search(q, pageable, jwt.getClaim("comercioId"));
	}

	@GetMapping("/{id}/appointments")
	public PageResponse<AdminAppointmentResponse> appointments(
			@PathVariable Long id,
			@RequestParam(defaultValue = "0") Integer page,
			@RequestParam(defaultValue = "20") Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal Jwt jwt) {
		Pageable pageable = Pageables.of(page, size, sort, "startsAt,desc");
		return appointments.customerAppointments(id, pageable, jwt.getClaim("comercioId"));
	}
}
