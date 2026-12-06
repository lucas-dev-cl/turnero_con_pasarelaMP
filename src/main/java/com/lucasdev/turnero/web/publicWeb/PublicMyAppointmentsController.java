package com.lucasdev.turnero.web.publicWeb;

import com.lucasdev.turnero.dto.myappointments.MyAppointmentsRequest;
import com.lucasdev.turnero.dto.myappointments.MyAppointmentsResponse;
import com.lucasdev.turnero.service.myappointments.MyAppointmentsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint publico "Ver mis turnos".
 *
 * <p>Ruta: {@code POST /api/v1/b/{slug}/my-appointments/request}. No requiere JWT
 * (la cadena publica de {@code SecurityConfig} permite todo lo que no sea
 * {@code /api/v1/admin/**}).</p>
 *
 * <p>Responde siempre {@code 202 Accepted} con el mismo mensaje, incluso si el
 * cliente no existe o no tiene turnos: la respuesta no sirve para averiguar si los
 * datos estan registrados. Solo cambian los errores de forma (400 datos invalidos),
 * comercio inexistente (404) y exceso de intentos (429).</p>
 */
@RestController
@RequestMapping("/api/v1/b/{slug}/my-appointments")
public class PublicMyAppointmentsController {

	/** Mensaje unico de respuesta, exista o no el cliente. */
	static final String MENSAJE_GENERICO = "Si encontramos turnos con esos datos, te los enviamos por mail.";

	private final MyAppointmentsService myAppointments;

	public PublicMyAppointmentsController(MyAppointmentsService myAppointments) {
		this.myAppointments = myAppointments;
	}

	@PostMapping("/request")
	public ResponseEntity<MyAppointmentsResponse> request(@PathVariable String slug,
			@Valid @RequestBody MyAppointmentsRequest body, HttpServletRequest request) {
		myAppointments.requestByEmail(slug, body.email(), body.phone(), clientIp(request));
		return ResponseEntity.accepted().body(new MyAppointmentsResponse(MENSAJE_GENERICO));
	}

	/**
	 * IP del cliente para el limite de intentos. Detras de un proxy llega en
	 * {@code X-Forwarded-For}; se toma la primera (la del cliente original).
	 */
	private static String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			return forwarded.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}
}
