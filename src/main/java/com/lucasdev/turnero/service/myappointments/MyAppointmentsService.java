package com.lucasdev.turnero.service.myappointments;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.comercio.Comercio;
import com.lucasdev.turnero.domain.customer.Customer;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.mail.EmailDispatcher;
import com.lucasdev.turnero.mail.MisTurnosMailer;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.customer.CustomerRepository;
import com.lucasdev.turnero.service.comercio.ComercioPublicoResolver;
import com.lucasdev.turnero.service.customer.ContactNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * "Ver mis turnos": manda por mail los turnos futuros de un cliente.
 *
 * <p>El email no identifica al cliente (la identidad sigue siendo comercio +
 * telefono): identifica a los turnos. Un mismo telefono puede tener turnos pedidos
 * con emails distintos y cada email solo puede ver los suyos. Por eso el cliente
 * se busca por telefono y los turnos se filtran por
 * {@code appointment.contact_email}.</p>
 *
 * <p>Flujo (siempre responde igual, sin revelar si los datos existen):</p>
 * <ol>
 *   <li>Resolver el comercio por el slug de la URL (404 si no existe).</li>
 *   <li>Aplicar el limite de intentos por IP y por telefono (429).</li>
 *   <li>Normalizar email y telefono y buscar el cliente por comercio + telefono.</li>
 *   <li>Traer los turnos de ese cliente cuyo {@code contact_email} coincide con el
 *       email pedido y todavia no empezaron (sin N+1).</li>
 *   <li>Si hay turnos, mandar el mail al email pedido (el de esos turnos) y
 *       encolarlo: el envio no corre en la request.</li>
 * </ol>
 *
 * <p>Ante cualquier dato que no coincida se termina en silencio: el cliente ve el
 * mismo 202 y no se puede deducir si el email o el telefono estan registrados.</p>
 */
@Service
public class MyAppointmentsService {

	private static final Logger log = LoggerFactory.getLogger(MyAppointmentsService.class);

	private final ComercioPublicoResolver comercios;
	private final CustomerRepository customers;
	private final AppointmentRepository appointments;
	private final ContactNormalizer normalizer;
	private final MisTurnosMailer mailer;
	private final EmailDispatcher dispatcher;
	private final RequestRateLimiter rateLimiter;
	private final Clock clock;

	public MyAppointmentsService(ComercioPublicoResolver comercios, CustomerRepository customers,
			AppointmentRepository appointments, ContactNormalizer normalizer, MisTurnosMailer mailer,
			EmailDispatcher dispatcher, RequestRateLimiter rateLimiter, Clock clock) {
		this.comercios = comercios;
		this.customers = customers;
		this.appointments = appointments;
		this.normalizer = normalizer;
		this.mailer = mailer;
		this.dispatcher = dispatcher;
		this.rateLimiter = rateLimiter;
		this.clock = clock;
	}

	/**
	 * Pide el mail con los turnos del cliente.
	 *
	 * @param slug  comercio de la URL publica
	 * @param email email informado por el cliente
	 * @param phone telefono informado por el cliente (se normaliza)
	 * @param ip    IP del pedido, para el limite de intentos
	 * @throws ApiException 404 si el comercio no existe, 429 si se excedio el limite
	 */
	@Transactional(readOnly = true)
	public void requestByEmail(String slug, String email, String phone, String ip) {
		log.info("Solicitud de mis turnos: slug={}, email={}, phone={}, ip={}", slug, email, phone, ip);

		Comercio comercio = comercios.porSlug(slug);
		log.debug("Comercio encontrado: id={}, nombre={}", comercio.getId(), comercio.getNombre());

		String emailNormalizado = normalizer.email(email);
		String telefonoNormalizado = normalizer.phone(phone);
		log.debug("Email normalizado: {}, telefono normalizado: {}", emailNormalizado, telefonoNormalizado);

		if (emailNormalizado == null || telefonoNormalizado == null) {
			log.warn("Email o telefono invalido despues de normalizar");
			return;
		}

		// Dos limites independientes: frenar una IP y frenar un telefono puntual
		// (asi no se puede inundar de mails a un tercero cambiando de IP).
		boolean ipPermitida = rateLimiter.tryConsume("ip:" + ip);
		boolean telefonoPermitido = rateLimiter.tryConsume("phone:" + telefonoNormalizado);
		log.debug("Rate limiter: ipPermitida={}, telefonoPermitido={}", ipPermitida, telefonoPermitido);

		if (!ipPermitida || !telefonoPermitido) {
			log.warn("Rate limiter rechazado: ip={}, phone={}", ip, telefonoNormalizado);
			throw ApiException.tooManyRequests("TOO_MANY_REQUESTS",
					"Demasiados intentos, proba en unos minutos");
		}

		// La identidad del cliente es el telefono; el email identifica a los turnos.
		Customer cliente = customers.findByPhoneAndComercioId(telefonoNormalizado, comercio.getId())
				.orElse(null);
		if (cliente == null) {
			log.info("Cliente no encontrado con comercioId={}, phone={}", comercio.getId(), telefonoNormalizado);
			return;
		}
		log.info("Cliente encontrado: id={}, nombre={}", cliente.getId(), cliente.getName());

		List<Appointment> turnos = appointments.findUpcomingByContactEmail(comercio.getId(), cliente.getId(),
				emailNormalizado, OffsetDateTime.now(clock));
		log.info("Turnos encontrados para el email pedido: {}", turnos.size());

		if (turnos.isEmpty()) {
			log.info("El email no tiene turnos futuros para ese cliente");
			return;
		}

		// El destinatario es el email pedido (el contact_email de esos turnos), no
		// customer.email: ese puede ser un email viejo o de otra persona.
		log.info("Encolando email para {} con {} turnos", emailNormalizado, turnos.size());
		dispatcher.dispatch(mailer.armar(comercio, emailNormalizado, cliente.getName(), turnos));
	}
}
