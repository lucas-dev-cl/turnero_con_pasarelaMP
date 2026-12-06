package com.lucasdev.turnero.service.customer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.lucasdev.turnero.domain.comercio.Comercio;
import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import com.lucasdev.turnero.service.comercio.ComercioPublicoResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.barber.BarberService;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.domain.barber.WorkingHours;
import com.lucasdev.turnero.domain.promotion.Promotion;
import com.lucasdev.turnero.dto.appointment.ActiveRequest;
import com.lucasdev.turnero.dto.barber.AdminBarberResponse;
import com.lucasdev.turnero.dto.service.AdminServiceResponse;
import com.lucasdev.turnero.dto.barber.BarberRequest;
import com.lucasdev.turnero.dto.barber.BarberResponse;
import com.lucasdev.turnero.dto.service.ServicePromotionResponse;
import com.lucasdev.turnero.dto.service.ServiceRequest;
import com.lucasdev.turnero.dto.service.ServiceResponse;
import com.lucasdev.turnero.dto.workingHours.WorkingHoursRequest;
import com.lucasdev.turnero.dto.workingHours.WorkingHoursResponse;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.barber.BarberRepository;
import com.lucasdev.turnero.repo.barber.BarberServiceRepository;
import com.lucasdev.turnero.repo.barber.ServiceRepository;
import com.lucasdev.turnero.repo.barber.WorkingHoursRepository;

@Service
public class CatalogService {

	private final ServiceRepository services;
	private final BarberRepository barbers;
	private final BarberServiceRepository assignments;
	private final WorkingHoursRepository workingHours;
	private final ComercioRepository comercio;
	private final ComercioPublicoResolver comerciosPublicos;

	public CatalogService(ServiceRepository services, BarberRepository barbers,
			BarberServiceRepository assignments, WorkingHoursRepository workingHours, ComercioRepository comercio,
			ComercioPublicoResolver comerciosPublicos) {
		this.services = services;
		this.barbers = barbers;
		this.assignments = assignments;
		this.workingHours = workingHours;
		this.comercio = comercio;
		this.comerciosPublicos = comerciosPublicos;
	}

	/** Comercio dueño del slug publico (404 si no existe o esta inactivo). */
	public Comercio requireBySlug(String slug) {
		return comerciosPublicos.porSlug(slug);
	}

	/**
	 * Se muestran los servicios activos por nombre para el público
	 *
	 * @return ServiceResponse los servicios mapeados
	 */
	@Transactional(readOnly = true)
	public List<ServiceResponse> publicServices(String slug) {
		Long comercioId = requireBySlug(slug).getId();
		return services.findActiveWithPromotions(comercioId).stream()
				.map(this::toPublicService)
				.toList();
	}

	/**
	 * Barberos disponibles según el servicio, si el servicio es 'null' se muestran los barberos disponibles
	 * Si no es null, entonces se muestran los barberos disponibles para esa tarea/servicio
	 * @param serviceId
	 * @return
	 */
	@Transactional(readOnly = true)
	public List<BarberResponse> publicBarbers(String slug, Long serviceId) {
		Long comercioId = requireBySlug(slug).getId();

		List<Barber> found;
		if (serviceId == null) {
			found = barbers.findByComercioIdAndActiveTrueOrderByNameAsc(comercioId);
		} else {
			ServiceOffering service = services.findActive(serviceId, comercioId)
					.orElseThrow(() -> ApiException.notFound("SERVICE_NOT_AVAILABLE", "El servicio no esta disponible"));
			found = assignments.findActiveBarbersForService(service.getId());
		}

		Map<Long, List<Long>> serviceIds = activeServiceIds(found);
		return found.stream()
				.map(b -> new BarberResponse(b.getId(), b.getName(),
						serviceIds.getOrDefault(b.getId(), List.of())))
				.toList();
	}

	/**
	 * Obtenemos todos los servicios, estén o no activos
	 *
	 * @return
	 */
	@Transactional(readOnly = true)
	public List<AdminServiceResponse> adminServices(Long comercioId) {
		return services.findAllByComercioIdOrderByNameAsc(comercioId)
				.stream()
				.map(this::toAdminService)
				.toList();	}

	/**
	 * Creamos un servicio
	 *
	 * @param request datos para crear el servicio correctamente
	 * @return
	 */
	@Transactional
	public AdminServiceResponse createService(ServiceRequest request, Long comercioId) {
		ServiceOffering service = new ServiceOffering();
		service.setComercio(comercio.getReferenceById(comercioId)); // Aplicamos el servicio al comercio correspondiente
		apply(service, request);
		return toAdminService(services.save(service));
	}

	/**
	 * Edita nombre, duración, precio y, si viene, active. Se guarda sin save() por estar gestionado por JPA
	 *
	 * @param id
	 * @param request
	 * @return
	 */
	@Transactional
	public AdminServiceResponse updateService(Long id, ServiceRequest request, Long comercioId) {
		ServiceOffering service = requireService(id, comercioId);
		apply(service, request);
		return toAdminService(service);
	}

	/**
	 * Activa o desactiva un servicio específico
	 *
	 * @param id
	 * @param request
	 * @return
	 */
	@Transactional
	public AdminServiceResponse setServiceActive(Long id, ActiveRequest request, Long comercioId) {
		ServiceOffering service = requireService(id, comercioId);
		service.setActive(request.active());
		return toAdminService(service);
	}

	/**
	 * Obtenemos todos los barberos
	 *
	 * @return
	 */
	@Transactional(readOnly = true)
	public List<AdminBarberResponse> adminBarbers(Long comercioId) {
		return barbers.findAllWithServicesByComercioId(comercioId).stream()
				.map(b -> toAdminBarber(b, b.getAssignments()))
				.toList();
	}

	/**
	 * Creamos un barbero y le asignamos sus servicios
	 *
	 * @param request
	 * @return
	 */
	@Transactional
	public AdminBarberResponse createBarber(BarberRequest request, Long comercioId) {
		Barber barber = new Barber();
		barber.setName(request.name().trim());
		barber.setActive(request.active() == null || request.active());
		barber.setComercio(comercio.getReferenceById(comercioId));
		if (request.commissionPct() != null) {
			barber.setCommissionPct(request.commissionPct());
		}
		barbers.save(barber);
		applyAssignments(barber, request.services(), comercioId);
		return toAdminBarber(barber);
	}

	/**
	 * Actualizamos un barbero, edita los datos y sus asignaciones
	 *
	 * @param id
	 * @param request
	 * @return
	 */
	@Transactional
	public AdminBarberResponse updateBarber(Long id, BarberRequest request, Long comercioId) {
		Barber barber = requireBarber(id, comercioId);
		barber.setName(request.name().trim());
		if (request.active() != null) {
			barber.setActive(request.active());
		}
		// Si no viene, la comision no cambia
		if (request.commissionPct() != null) {
			barber.setCommissionPct(request.commissionPct());
		}
		applyAssignments(barber, request.services(), comercioId);
		return toAdminBarber(barber);
	}

	/**
	 * Activa o desactiva un barbero
	 *
	 * @param id
	 * @param request
	 * @return
	 */
	@Transactional
	public AdminBarberResponse setBarberActive(Long id, ActiveRequest request, Long comercioId) {
		Barber barber = requireBarber(id, comercioId);
		barber.setActive(request.active());
		return toAdminBarber(barber);
	}

	/**
	 * Devuelve las horas trabajadas de un barbero específico
	 *
	 * @param barberId
	 * @return
	 */
	@Transactional(readOnly = true)
	public WorkingHoursResponse workingHours(Long barberId, Long comercioId) {
		Barber barber = requireBarber(barberId, comercioId);
		List<WorkingHoursResponse.Hour> hours = workingHours.findByBarberId(barber.getId()).stream()
				.map(item -> new WorkingHoursResponse.Hour(item.getId(), item.getWeekday(), item.getStartTime(),
						item.getEndTime()))
				.toList();
		return new WorkingHoursResponse(barber.getId(), hours);
	}

	@Transactional
	public WorkingHoursResponse replaceWorkingHours(Long barberId, WorkingHoursRequest request, Long comercioId) {
		Barber barber = requireBarber(barberId, comercioId);

		// Validamos la fecha de finalización de la jornada con la de la iniciación
		for (WorkingHoursRequest.Hour hour : request.hours()) {
			if (!hour.endTime().isAfter(hour.startTime())) {
				throw new ApiException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST,
						"La hora de fin debe ser posterior a la de inicio");
			}
		}

		workingHours.deleteByBarberId(barber.getId());
		// Ejecutamos el delete
		workingHours.flush();

		// Almacenamos las horas de trabajo del barbero
		List<WorkingHours> saved = new ArrayList<>();

		// Establecemos las jornadas del barbero
		for (WorkingHoursRequest.Hour hour : request.hours()) {
			WorkingHours item = new WorkingHours();
			item.setBarber(barber);
			item.setWeekday(hour.weekday());
			item.setStartTime(hour.startTime());
			item.setEndTime(hour.endTime());
			saved.add(workingHours.save(item));
		}

		// Mapeamos las jornadas para retornarlas
		List<WorkingHoursResponse.Hour> hours = saved.stream()
				.sorted((a, b) -> a.getWeekday().equals(b.getWeekday())
						? a.getStartTime().compareTo(b.getStartTime())
						: a.getWeekday().compareTo(b.getWeekday()))
				.map(item -> new WorkingHoursResponse.Hour(item.getId(), item.getWeekday(), item.getStartTime(),
						item.getEndTime()))
				.toList();
		return new WorkingHoursResponse(barber.getId(), hours);
	}

	// Buscamos servicio según su ID e ID de comercio
	private ServiceOffering requireService(Long id, Long comercioId) {
		return services.findByIdAndComercioId(id, comercioId)
				.orElseThrow(() -> ApiException.notFound("SERVICE_NOT_FOUND", "Servicio no encontrado"));
	}

	private Map<Long, ServiceOffering> requireServices(List<BarberRequest.Assignment> requested, Long comercioId) {
		Set<Long> ids = requested.stream()
				.map(BarberRequest.Assignment::serviceId)
				.collect(Collectors.toSet());

		Map<Long, ServiceOffering> found = services.findAllByIdInAndComercioId(ids, comercioId).stream()
				.collect(Collectors.toMap(ServiceOffering::getId, Function.identity()));

		if (found.size() != ids.size()) {
			throw ApiException.notFound("SERVICE_NOT_FOUND", "El servicio no existe");
		}
		return found;
	}

	// Buscamos barbero según su ID
	public Barber requireBarber(Long id, Long comercioId) {
		return barbers.findByIdAndComercioId(id, comercioId)
				.orElseThrow(() -> ApiException.notFound("BARBER_NOT_FOUND", "El barbero no existe"));
	}

	// Establecemos los datos de la request al servicio
	private void apply(ServiceOffering service, ServiceRequest request) {
		service.setName(request.name().trim());
		service.setDurationMin(request.durationMin());
		service.setPrice(request.price());
		if (request.active() != null) {
			service.setActive(request.active());
		}
	}

	/**
	 * Aplicamos y establecemos las tareas a cada barbero
	 *
	 * @param barber
	 * @param requested
	 */
	private void applyAssignments(Barber barber, List<BarberRequest.Assignment> requested, Long comercioId) {
		if (requested == null) {
			return;
		}

		// Traemos todos los servicios pedidos en UNA sola consulta
		Map<Long, ServiceOffering> servicesById = requireServices(requested, comercioId);

		// Traemos las asignaciones actuales del barbero en UNA consulta
		Map<Long, BarberService> existing = new LinkedHashMap<>();
		for (BarberService assignment : assignments.findByBarberId(barber.getId())) {
			existing.put(assignment.getService().getId(), assignment);
		}

		Set<Long> touched = new HashSet<>();

		// Recorremos sin volver a consultar a la BD
		for (BarberRequest.Assignment item : requested) {
			ServiceOffering service = servicesById.get(item.serviceId());
			boolean active = item.active() == null || item.active();

			BarberService assignment = existing.get(item.serviceId());
			if (assignment == null) {
				assignments.save(BarberService.of(barber, service, active));
			} else {
				assignment.setActive(active);
			}
			touched.add(item.serviceId());
		}

		// Desactivamos lo que no vino en la lista completa
		for (BarberService assignment : existing.values()) {
			if (!touched.contains(assignment.getService().getId())) {
				assignment.setActive(false);
			}
		}
	}

	private Map<Long, List<Long>> activeServiceIds(List<Barber> barbersList) {
		return assignments.findActiveByBarberIds(barbersList
						.stream().map(Barber::getId).toList()) // Lita de ids de los barberos
							.stream()
							.collect(Collectors.groupingBy(a -> a.getBarber().getId(), // Agrupacion de los ids de los barberos y una lista de ids de los servicios que ofrecen
									Collectors.mapping(a -> a.getService().getId(), Collectors.toList())));

	}

	private AdminServiceResponse toAdminService(ServiceOffering service) {
		return new AdminServiceResponse(service.getId(), service.getName(), service.getDurationMin(),
				service.getPrice(), service.isActive());
	}

	private ServiceResponse toPublicService(ServiceOffering service) {
		List<ServicePromotionResponse> activePromotions = service.getPromotions().stream()
				.filter(Promotion::isActive)
				.map(p -> new ServicePromotionResponse(
						p.getId(),
						p.getName(),
						p.getDiscountType().name(),
						p.getDiscountValue(),
						p.getStartsOn(),
						p.getEndsOn(),
						p.getStartTime(),
						p.getEndTime(),
						p.getWeekdays().stream().sorted().toList()
				))
				.toList();
		return new ServiceResponse(service.getId(), service.getName(), service.getDurationMin(),
				service.getPrice(), activePromotions);
	}

	// Un solo barbero: crear, editar y activar
	private AdminBarberResponse toAdminBarber(Barber barber) {
		return toAdminBarber(barber, assignments.findByBarberIdsWithService(List.of(barber.getId())));
	}

	// Mapeo de varios barberos
	// Solo mapea: no consulta la base
	private AdminBarberResponse toAdminBarber(Barber barber, List<BarberService> barberAssignments) {
		List<AdminBarberResponse.Assignment> services = barberAssignments.stream()
				.map(a -> new AdminBarberResponse.Assignment(a.getService().getId(),
						a.getService().getName(), a.isActive()))
				.toList();
		return new AdminBarberResponse(barber.getId(), barber.getName(), barber.isActive(), services,
				barber.getCommissionPct());
	}
}
