package com.lucasdev.turnero.service.appointment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.lucasdev.turnero.domain.comercio.Comercio;
import com.lucasdev.turnero.domain.pagoMp.EstadoPago;
import com.lucasdev.turnero.domain.pagoMp.Pago;
import com.lucasdev.turnero.service.promotion.DiscountCalculator;
import com.lucasdev.turnero.service.settings.SettingsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.appointment.AppointmentSource;
import com.lucasdev.turnero.domain.appointment.AppointmentStatus;
import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.setting.BusinessSettings;
import com.lucasdev.turnero.domain.customer.Customer;
import com.lucasdev.turnero.domain.promotion.Promotion;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.dto.appointment.AdminAppointmentResponse;
import com.lucasdev.turnero.dto.appointment.AvailabilityResponse;
import com.lucasdev.turnero.dto.appointment.ChangeStatusRequest;
import com.lucasdev.turnero.dto.appointment.CreateAppointmentRequest;
import com.lucasdev.turnero.dto.barber.BarberEarningsResponse;
import com.lucasdev.turnero.dto.promotion.ManualDiscountRequest;
import com.lucasdev.turnero.dto.PageResponse;
import com.lucasdev.turnero.dto.appointment.PublicAppointmentResponse;
import com.lucasdev.turnero.dto.appointment.RescheduleRequest;
import com.lucasdev.turnero.dto.week.WeekAgendaResponse;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.barber.BarberRepository;
import com.lucasdev.turnero.repo.barber.BarberServiceRepository;
import com.lucasdev.turnero.repo.customer.CustomerRepository;
import com.lucasdev.turnero.repo.promotion.PromotionRepository;
import com.lucasdev.turnero.repo.barber.ServiceRepository;
import com.lucasdev.turnero.repo.barber.TimeOffRepository;
import com.lucasdev.turnero.repo.barber.WorkingHoursRepository;
import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import com.lucasdev.turnero.service.comercio.ComercioAccesoService;
import com.lucasdev.turnero.service.comercio.ComercioPublicoResolver;
import com.lucasdev.turnero.service.customer.ContactNormalizer;
import com.lucasdev.turnero.specification.AppointmentSpecifications;

@Service
public class AppointmentService {

	private final AppointmentRepository appointments;
	private final ServiceRepository services;
	private final BarberRepository barbers;
	private final BarberServiceRepository assignments;
	private final CustomerRepository customers;
	private final WorkingHoursRepository workingHours;
	private final TimeOffRepository timeOffs;
	private final PromotionRepository promotions;
	private final SettingsService settingsService;
	private final AvailabilityService availabilityService;
	private final SlotValidationService slotValidation;
	private final AppointmentDiscountService appointmentDiscount;
	private final ComercioAccesoService comercioAcceso;
	private final ComercioRepository comercios;
	private final ComercioPublicoResolver comerciosPublicos;
	private final ContactNormalizer contactos;
	private final com.lucasdev.turnero.repo.pago.PagoRepository pagos;
	private final ZoneId zone;

	public AppointmentService(AppointmentRepository appointments, ServiceRepository services,
			BarberRepository barbers, BarberServiceRepository assignments, CustomerRepository customers,
			WorkingHoursRepository workingHours, TimeOffRepository timeOffs, PromotionRepository promotions,
			SettingsService settingsService, AvailabilityService availabilityService,
			SlotValidationService slotValidation, AppointmentDiscountService appointmentDiscount,
			ComercioAccesoService comercioAcceso, ComercioRepository comercios,
			ComercioPublicoResolver comerciosPublicos, ContactNormalizer contactos,
			com.lucasdev.turnero.repo.pago.PagoRepository pagos,
			@Value("${turnero.time-zone:America/Argentina/Buenos_Aires}") String timeZone) {
		this.appointments = appointments;
		this.services = services;
		this.barbers = barbers;
		this.assignments = assignments;
		this.customers = customers;
		this.workingHours = workingHours;
		this.timeOffs = timeOffs;
		this.promotions = promotions;
		this.settingsService = settingsService;
		this.availabilityService = availabilityService;
		this.slotValidation = slotValidation;
		this.appointmentDiscount = appointmentDiscount;
		this.comercioAcceso = comercioAcceso;
		this.comercios = comercios;
		this.comerciosPublicos = comerciosPublicos;
		this.contactos = contactos;
		this.pagos = pagos;
		this.zone = ZoneId.of(timeZone);
	}

	/**
	 * Creamos la cita que solicita el cliente
	 *
 	 * @param request Datos de la cita
	 * @return PublicAppointmentResponse Retornamos una response de la cita creada para el front
	 */
	@Transactional
	public PublicAppointmentResponse createPublic(String slug, CreateAppointmentRequest request) {
		// El comercio sale del slug publico; nunca del cuerpo del pedido.
		Comercio comercio = comerciosPublicos.porSlug(slug);
		return toPublic(create(request, AppointmentSource.WEB, true, comercio.getId()));
	}

	/**
	 * Buscamos una cita por el token del usuario
	 *
	 * @param token
	 * @return PublicAppointmentResponse
	 */
	@Transactional(readOnly = true)
	public PublicAppointmentResponse findByToken(UUID token) {
		return toPublic(requireByToken(token));
	}

	/**
	 * Obtenemos la cita desde el token y verificamos la disponibilidad de la cita
	 *
	 * @param token
	 * @param from
	 * @param to
	 * @param barberId
	 * @return
	 */
	@Transactional(readOnly = true)
	public AvailabilityResponse availabilityForToken(UUID token, LocalDate from, LocalDate to, Long barberId) {
		Appointment appointment = requireByToken(token);
		return availabilityService.availability(appointment.getService().getId(), from, to, barberId,
				appointment.getId(), appointment.getComercio().getId());
	}

	/**
	 * Cancelamos la cita por token
	 *
	 * @param token
	 * @return
	 */
	@Transactional
	public PublicAppointmentResponse cancelByToken(UUID token) {
		Appointment appointment = requireByToken(token);
		// Sólo se cancela un turno pendiente: el cliente reservó pero todavía no fue atendido.
		if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
			throw ApiException.conflict("INVALID_STATUS_TRANSITION", "El turno ya no puede cancelarse");
		}
		BusinessSettings settings = settingsService.current(appointment.getComercio().getId());
		if (OffsetDateTime.now(zone).isAfter(appointment.getStartsAt().minusMinutes(settings.getCancelNoticeMin()))) {
			throw ApiException.conflict("CANCELLATION_WINDOW_CLOSED",
					"Ya paso el plazo minimo para cancelar el turno");
		}
		appointment.setStatus(AppointmentStatus.CANCELLED);
		return toPublic(appointment);
	}

	@Transactional
	public PublicAppointmentResponse rescheduleByToken(UUID token, RescheduleRequest request) {
		Appointment appointment = requireByToken(token);
		// Igual que la cancelación: sólo se reprograma mientras el turno está pendiente.
		if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
			throw ApiException.conflict("INVALID_STATUS_TRANSITION", "El turno ya no puede reprogramarse");
		}
		BusinessSettings settings = settingsService.current(appointment.getComercio().getId());
		if (OffsetDateTime.now(zone).isAfter(appointment.getStartsAt().minusMinutes(settings.getCancelNoticeMin()))) {
			throw ApiException.conflict("CANCELLATION_WINDOW_CLOSED",
					"Ya paso el plazo minimo para reprogramar el turno");
		}
		applyReschedule(appointment, request, true, appointment.getComercio().getId());
		return toPublic(appointment);
	}

	// SERVICIOS ADMIN

	/**
	 * Creamos una cita desde el panel de administración
	 *
	 * @param request datos para poder generar la cita
	 * @return Retornamos una 'response' generada por el panel admin
	 */
	@Transactional
	public AdminAppointmentResponse createAdmin(CreateAppointmentRequest request, Long comercioId) {
		return toAdmin(create(request, AppointmentSource.ADMIN, false, comercioId));
	}

	/**
	 * Obtenemos los datos de una cita desde su ID en el panel de admin
	 *
	 * @param id
	 * @return
	 */
	@Transactional(readOnly = true)
	public AdminAppointmentResponse get(Long id, Long comercioId) {
		return toAdmin(requireById(id, comercioId));
	}

	@Transactional(readOnly = true)
	public PageResponse<AdminAppointmentResponse> search(LocalDate from, LocalDate to, Long barberId,
			AppointmentStatus status, String q, Pageable pageable) {
		OffsetDateTime fromInstant = from == null ? null : slotValidation.startOfDay(from);
		OffsetDateTime toInstant = to == null ? null : slotValidation.startOfDay(to.plusDays(1));

		Specification<Appointment> specification = AppointmentSpecifications.withFilters(fromInstant, toInstant,
				barberId, status, q);
		Page<Appointment> page = appointments.findAll(specification, pageable);
		return PageResponse.from(page.map(this::toAdmin));
	}

	@Transactional(readOnly = true)
	public WeekAgendaResponse week(LocalDate from, Long barberId) {
		if (from == null) {
			throw ApiException.badRequest("INVALID_DATE_RANGE", "La fecha from es obligatoria");
		}
		LocalDate to = from.plusDays(6);
		List<Appointment> found = appointments.findInRange(slotValidation.startOfDay(from),
				slotValidation.startOfDay(from.plusDays(7)), barberId);
		Map<LocalDate, List<AdminAppointmentResponse>> byDay = found.stream()
				.collect(Collectors.groupingBy(
						appointment -> appointment.getStartsAt().atZoneSameInstant(zone).toLocalDate(),
						Collectors.mapping(this::toAdmin, Collectors.toList())));
		List<WeekAgendaResponse.Day> days = IntStream.range(0, 7)
				.mapToObj(offset -> from.plusDays(offset))
				.map(date -> new WeekAgendaResponse.Day(date,
						byDay.getOrDefault(date, List.of()).stream()
								.sorted((a, b) -> a.startsAt().compareTo(b.startsAt()))
								.toList()))
				.toList();
		return new WeekAgendaResponse(from, to, days);
	}

	@Transactional(readOnly = true)
	public PageResponse<AdminAppointmentResponse> customerAppointments(Long customerId, Pageable pageable, Long comercioId) {
		Customer customer = customers.findByIdAndComercioId(customerId, comercioId)
				.orElseThrow(() -> ApiException.notFound("CUSTOMER_NOT_FOUND", "Cliente no encontrado"));
		Page<Appointment> page = appointments.findByCustomerId(customer.getId(), pageable);
		return PageResponse.from(page.map(this::toAdmin));
	}

	/**
	 * Cambio de estado de una cita específica según el ID
	 *
	 * @param id ID de la cita
	 * @param request Request del cambio del status de la cita
	 * @return
	 */
	@Transactional
	public AdminAppointmentResponse changeStatus(Long id, ChangeStatusRequest request, Long comercioId) {
		Appointment appointment = requireById(id, comercioId);
		AppointmentStatus target = request.status();
		if (target == null) {
			throw ApiException.badRequest("VALIDATION_FAILED", "El estado destino es obligatorio");
		}

		// Punto de partida: el turno pendiente (COMPLETED).
		// Destinos válidos: CONFIRMED (atendido y cobrado), CANCELLED y NO_SHOW.
		if (appointment.getStatus() != AppointmentStatus.COMPLETED || target == AppointmentStatus.COMPLETED) {
			throw ApiException.conflict("INVALID_STATUS_TRANSITION",
					"No se puede pasar de " + appointment.getStatus() + " a " + target);
		}
		appointment.setStatus(target);

		if (target == AppointmentStatus.CONFIRMED) {
			// El trigger de la base copia el porcentaje del barbero; lo reflejamos en memoria para la respuesta
			appointment.setCommissionPct(appointment.getBarber().getCommissionPct());
		}
		return toAdmin(appointment);
	}

	/**
	 * Cambiamos el cronograma de la cita
	 *
	 * @param id ID de la cita
	 * @param request Datos de reprogramación
	 * @return
	 */
	@Transactional
	public AdminAppointmentResponse schedule(Long id, RescheduleRequest request, Long comercioId) {
		Appointment appointment = requireById(id, comercioId);
		if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
			throw ApiException.conflict("INVALID_STATUS_TRANSITION", "Solo se reprograman turnos pendientes");
		}
		applyReschedule(appointment, request, false, comercioId);
		return toAdmin(appointment);
	}

	/**
	 * Descuento manual: reemplaza la promocion del turno.
	 */
	@Transactional
	public AdminAppointmentResponse applyDiscount(Long id, ManualDiscountRequest request) {
		return toAdmin(appointmentDiscount.applyManual(id, request.amount(), request.reason()));
	}

	/**
	 * Quita la promocion o el descuento manual del turno.
	 */
	@Transactional
	public AdminAppointmentResponse clearDiscount(Long id) {
		return toAdmin(appointmentDiscount.clear(id));
	}

	/**
	 * Resumen de ganancias por barbero en un rango de fechas.
	 *
	 * @param from Fecha inicio (opcional, null = último mes)
	 * @param to Fecha fin (opcional, null = hoy)
	 * @return Lista de ganancias por barbero
	 */
	@Transactional(readOnly = true)
	public List<BarberEarningsResponse> earnings(LocalDate from, LocalDate to) {
		LocalDate today = LocalDate.now(zone);
		LocalDate defaultFrom = from == null ? today.minusMonths(1) : from;
		LocalDate defaultTo = to == null ? today : to;
		OffsetDateTime fromInstant = slotValidation.startOfDay(defaultFrom);
		OffsetDateTime toInstant = slotValidation.startOfDay(defaultTo.plusDays(1));
		return appointments.findEarnings(fromInstant, toInstant);
	}

	// ---------------------------------------------------------------- interno

	private Appointment create(CreateAppointmentRequest request, AppointmentSource source,
							   boolean enforceWindow, Long comercioId) {
		// El email del turno es obligatorio: es el destinatario de las confirmaciones
		// y la llave con la que el cliente ve sus turnos.
		String correo = contactos.email(request.customerEmail());
		if (correo == null) {
			throw ApiException.badRequest("VALIDATION_FAILED", "El email es obligatorio para reservar un turno");
		}

		ServiceOffering service = requireAvailableService(request.serviceId(), comercioId);
		Barber barber = requireAvailableBarber(request.barberId(), comercioId);
		OffsetDateTime startsAt = slotValidation.normalize(request.startsAt());
		OffsetDateTime endsAt = validateSlot(service, barber, startsAt, enforceWindow, null);

		Customer customer = resolveCustomer(request.customerName(), request.customerPhone(), correo, comercioId);
		ensureCustomerFree(customer.getId(), startsAt, endsAt, null);

		Appointment appointment = new Appointment();
		appointment.setComercio(comercios.getReferenceById(comercioId));
		appointment.setService(service);
		appointment.setBarber(barber);
		appointment.setCustomer(customer);
		// El email vive en el turno: el mismo cliente puede reservar con otro email.
		appointment.setContactEmail(correo);
		appointment.setStartsAt(startsAt);
		appointment.setEndsAt(endsAt);
		// El turno nace pendiente: el cliente lo pidió pero todavía no se atendió ni se cobró.
		appointment.setStatus(AppointmentStatus.COMPLETED);
		appointment.setSource(source);
		appointment.setPrice(service.getPrice());
		// La mejor promocion vigente se aplica sola; el cliente nunca envia precios
		applyBestDiscount(appointment, service, startsAt);
		appointment.setManageToken(UUID.randomUUID());
		appointment.setCreatedAt(OffsetDateTime.now(zone));
		persist(appointment);
		return appointment;
	}

	/**
	 * Aplicación de la reprogramación de la cita
	 *
	 * @param appointment Cita que se va a reprogramar
	 * @param request Datos que necesitamos de la reprogramación
	 * @param enforceWindow
	 */
	private void applyReschedule(Appointment appointment, RescheduleRequest request, boolean enforceWindow, Long comercioId) {
		// Obtenemos el barbero desde el objeto de la cita
		Barber barber = request.barberId() == null
				? appointment.getBarber()
				: requireAvailableBarber(request.barberId(), comercioId);

		// Obtenemos las fechas que abarca la cita
		OffsetDateTime startsAt = slotValidation.normalize(request.startsAt());
		OffsetDateTime endsAt = validateSlot(appointment.getService(), barber, startsAt, enforceWindow,
				appointment.getId());
		ensureCustomerFree(appointment.getCustomer().getId(), startsAt, endsAt, appointment.getId());

		// Actualizamos la cita
		appointment.setBarber(barber);
		appointment.setStartsAt(startsAt);
		appointment.setEndsAt(endsAt);
		appointment.setPrice(appointment.getService().getPrice());
		applyRescheduleDiscount(appointment, startsAt);
		persist(appointment);
	}

	/**
	 * Validamos el slot de la cita (barberid, barbername, start, etc)
	 *
	 * @param service
	 * @param barber
	 * @param startsAt
	 * @param enforceWindow
	 * @param excludeAppointmentId
	 * @return
	 */
	private OffsetDateTime validateSlot(ServiceOffering service, Barber barber, OffsetDateTime startsAt,
			boolean enforceWindow, Long excludeAppointmentId) {
		// Obtenemos la configuración del comercio dueño del servicio del turno
		BusinessSettings settings = settingsService.current(service.getComercio().getId());

		// Establecemos el horario de finalización según lo que dura el servicio
		OffsetDateTime endsAt = startsAt.plusMinutes(service.getDurationMin());

		// Comprobamos fechas
		if (enforceWindow) {
			// Tiempo más cercano al que se le puede asignar una cita
			OffsetDateTime earliest = OffsetDateTime.now(zone).plusMinutes(settings.getMinNoticeMin());

			// Máximo día al que se le puede asignar una cita
			LocalDate lastBookableDay = LocalDate.now(zone).plusDays(settings.getMaxDaysAhead());

			// Verificamos que la ficha de la cita esté dentro del rango establecido
			if (startsAt.isBefore(earliest) || startsAt.toLocalDate().isAfter(lastBookableDay)) {
				throw ApiException.conflict("OUTSIDE_BOOKING_WINDOW", "El horario esta fuera de la ventana de reserva");
			}
		}

		// Verificamos que el barbero ofrezca ese servicio
		if (!assignments.existsActiveAssignment(barber.getId(), service.getId())) {
			throw ApiException.conflict("BARBER_SERVICE_MISMATCH", "El barbero no realiza ese servicio");
		}
		// Verificamos que el horario de la cita esté dentro de la disponibilidad de tiempo del barbero
		if (!slotValidation.fitsWorkingHours(barber.getId(), startsAt, service.getDurationMin(),
				settings.getSlotIntervalMin())) {
			throw ApiException.conflict("SLOT_NOT_AVAILABLE", "El horario no esta dentro de la disponibilidad");
		}
		// Verificamos que el horario de la cita esté dentro de la jornada laboral del barbero elegido
		if (slotValidation.isBlocked(barber.getId(), startsAt, endsAt)) {
			throw ApiException.conflict("SLOT_NOT_AVAILABLE", "El barbero tiene una ausencia en ese horario");
		}
		// Verificamos que las citas no se superpongan
		if (slotValidation.isBusy(barber.getId(), startsAt, endsAt, excludeAppointmentId)) {
			throw ApiException.conflict("SLOT_TAKEN", "El horario ya esta reservado");
		}
		return endsAt;
	}


	private void ensureCustomerFree(Long customerId, OffsetDateTime start, OffsetDateTime end, Long excludeId) {
		// Verifica si el cliente ya tiene otro turno (distinto de excludeId) que pise ese horario
		if (slotValidation.isCustomerBusy(customerId, start, end, excludeId)) {
			// Lanza conflicto (409) para evitar que el cliente ocupe dos horarios superpuestos
			throw ApiException.conflict("CUSTOMER_ALREADY_BOOKED", "El cliente ya tiene un turno en ese horario");
		}
	}

	/**
	 * Busca el cliente del turno por telefono dentro del comercio y lo devuelve
	 * listo para asociar.
	 *
	 * <p>La identidad del cliente es (comercio, telefono): el email ya no participa
	 * de la busqueda porque es un dato del turno. {@code customer.email} queda como
	 * "primer email conocido" y solo se completa cuando esta en {@code null}; nunca
	 * se reemplaza por el de otra persona (si se pudiera, alguien reservaria con el
	 * telefono de otro para cambiarle el destinatario).</p>
	 *
	 * <p>El telefono se normaliza aca (via {@link ContactNormalizer}); el email ya
	 * llega normalizado y no nulo desde {@link #create}.</p>
	 *
	 * @param name       nombre informado (se guarda sin espacios sobrantes)
	 * @param phone      telefono informado (cualquier formato)
	 * @param email      email del turno, normalizado y no nulo
	 * @param comercioId comercio dueño del turno
	 * @return cliente existente o recien creado
	 */
	private Customer resolveCustomer(String name, String phone, String email, Long comercioId) {
		String telefono = contactos.phone(phone);
		if (telefono == null) {
			throw ApiException.badRequest("VALIDATION_FAILED", "El telefono es obligatorio");
		}
		String nombre = name.trim();

		return customers.findByPhoneAndComercioId(telefono, comercioId)
				.map(existing -> {
					existing.setName(nombre);
					// Primer email conocido: solo completa si falta, jamás pisa el guardado.
					if (existing.getEmail() == null) {
						existing.setEmail(email);
					}
					return existing;
				})
				.orElseGet(() -> {
					Customer customer = new Customer();
					customer.setName(nombre);
					customer.setPhone(telefono);
					customer.setEmail(email);
					customer.setComercio(comercios.getReferenceById(comercioId));
					return customers.save(customer);
				});
	}

	private void persist(Appointment appointment) {
		try {
			// Guarda y fuerza el flush inmediato hacia la base de datos para detectar violaciones al instante
			appointments.saveAndFlush(appointment);
		} catch (DataIntegrityViolationException ex) {
			// Traduce el error de integridad/concurrencia en un conflicto de turno ya ocupado
			throw ApiException.conflict("SLOT_TAKEN", "El horario acaba de ser reservado por otro cliente");
		}
	}

	private ServiceOffering requireAvailableService(Long id, Long comercioId) {
		return services.findActive(id, comercioId)
				.orElseThrow(() -> ApiException.notFound("SERVICE_NOT_AVAILABLE", "El servicio no esta disponible"));
	}

	private Barber requireAvailableBarber(Long id, Long comercioId) {
		return barbers.findByIdAndComercioId(id, comercioId).filter(Barber::isActive)
				.orElseThrow(() -> ApiException.notFound("BARBER_NOT_AVAILABLE", "El barbero no esta disponible"));
	}

	private Appointment requireById(Long id, Long comercioId) {
		return appointments.findWithPromotionByIdAndComercioId(id, comercioId)
				.orElseThrow(() -> ApiException.notFound("APPOINTMENT_NOT_FOUND", "El turno no existe"));
	}

	private Appointment requireByToken(UUID token) {
		return appointments.findWithPromotionByManageToken(token)
				.orElseThrow(() -> ApiException.notFound("APPOINTMENT_NOT_FOUND", "El turno no existe"));
	}

	/**
	 * Busca y aplica la mejor promocion vigente para el horario indicado.
	 */
	private void applyBestDiscount(Appointment appointment, ServiceOffering service, OffsetDateTime startsAt) {
		Optional<DiscountCalculator.Applied> best = bestDiscount(service, startsAt);
		if (best.isPresent()) {
			appointment.setPromotion(best.get().promotion());
			appointment.setDiscountAmount(best.get().amount());
			appointment.setDiscountReason(null);
		} else {
			resetDiscount(appointment);
		}
	}

	/**
	 * Al reprogramar: el descuento manual se conserva; la promocion se conserva si sigue aplicando en el
	 * nuevo horario. Si no, se busca la mejor promocion vigente y, si no hay, se quita.
	 */
	private void applyRescheduleDiscount(Appointment appointment, OffsetDateTime startsAt) {
		BigDecimal current = appointment.getDiscountAmount() == null ? BigDecimal.ZERO
				: appointment.getDiscountAmount();
		if (appointment.getPromotion() == null && current.signum() > 0) {
			return;
		}
		Promotion promotion = appointment.getPromotion();
		if (promotion != null
				&& DiscountCalculator.applies(promotion, appointment.getService(), startsAt, zone)) {
			return;
		}
		applyBestDiscount(appointment, appointment.getService(), startsAt);
	}

	private Optional<DiscountCalculator.Applied> bestDiscount(ServiceOffering service, OffsetDateTime startsAt) {
		LocalDate date = startsAt.atZoneSameInstant(zone).toLocalDate();
		return DiscountCalculator.best(promotions.findCandidates(date), service, startsAt, zone);
	}

	private void resetDiscount(Appointment appointment) {
		appointment.setPromotion(null);
		appointment.setDiscountAmount(BigDecimal.ZERO);
		appointment.setDiscountReason(null);
	}

	private BigDecimal discountOf(Appointment appointment) {
		return appointment.getDiscountAmount() == null ? BigDecimal.ZERO : appointment.getDiscountAmount();
	}

	/**
	 * Precio final: precio de lista menos el descuento guardado en el turno.
	 */
	private BigDecimal finalPrice(Appointment appointment) {
		BigDecimal price = appointment.getPrice() == null ? BigDecimal.ZERO : appointment.getPrice();
		return price.subtract(discountOf(appointment)).max(BigDecimal.ZERO);
	}

	private Long promotionId(Appointment appointment) {
		return appointment.getPromotion() == null ? null : appointment.getPromotion().getId();
	}

	private String promotionName(Appointment appointment) {
		return appointment.getPromotion() == null ? null : appointment.getPromotion().getName();
	}

	private EstadoPago getPaymentStatus(Long appointmentId) {
		return pagos.findByTurnoId(appointmentId)
				.map(Pago::getEstado)
				.orElse(null);
	}

	private PublicAppointmentResponse toPublic(Appointment appointment) {
		return new PublicAppointmentResponse(appointment.getId(), appointment.getManageToken(),
				appointment.getService().getId(), appointment.getService().getName(), appointment.getBarber().getId(),
				appointment.getBarber().getName(), appointment.getCustomer().getName(), appointment.getStartsAt(),
				appointment.getEndsAt(), appointment.getStatus(), appointment.getPrice(),
				discountOf(appointment), finalPrice(appointment), promotionName(appointment),
				getPaymentStatus(appointment.getId()));
	}

	private AdminAppointmentResponse toAdmin(Appointment appointment) {
		return new AdminAppointmentResponse(appointment.getId(), appointment.getManageToken(),
				appointment.getService().getId(), appointment.getService().getName(), appointment.getBarber().getId(),
				appointment.getBarber().getName(), appointment.getCustomer().getId(),
				appointment.getCustomer().getName(), appointment.getCustomer().getPhone(), appointment.getStartsAt(),
				appointment.getEndsAt(), appointment.getStatus(), appointment.getSource(), appointment.getPrice(),
				discountOf(appointment), finalPrice(appointment), promotionId(appointment),
				promotionName(appointment), appointment.getDiscountReason(), appointment.getCommissionPct(),
				appointment.getCreatedAt(), getPaymentStatus(appointment.getId()));
	}
}
