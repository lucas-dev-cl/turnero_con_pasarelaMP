package com.lucasdev.turnero.service.promotion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.promotion.DiscountType;
import com.lucasdev.turnero.domain.promotion.Promotion;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.dto.appointment.ActiveRequest;
import com.lucasdev.turnero.dto.PageResponse;
import com.lucasdev.turnero.dto.promotion.PromotionRequest;
import com.lucasdev.turnero.dto.promotion.PromotionResponse;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.promotion.PromotionRepository;
import com.lucasdev.turnero.repo.barber.ServiceRepository;
import com.lucasdev.turnero.specification.PromotionSpecifications;

@Service
public class PromotionService {

	private static final BigDecimal HUNDRED = new BigDecimal("100");

	private final PromotionRepository promotions;
	private final ServiceRepository services;
	private final ComercioRepository comercio;

	public PromotionService(PromotionRepository promotions, ServiceRepository services, ComercioRepository comercio) {
		this.promotions = promotions;
		this.services = services;
		this.comercio = comercio;
	}

	/**
	 * Listado paginado. Primero se resuelven los ids y el total de la pagina y despues se traen las
	 * colecciones con join fetch, para no paginar con fetch de colecciones.
	 */
	@Transactional(readOnly = true)
	public PageResponse<PromotionResponse> search(Boolean active, String q, LocalDate validOn,
												  Pageable pageable, Long comercioId) {
		// El filtro por comercio va dentro de la specification
		Page<Promotion> page = promotions.findAll(
				PromotionSpecifications.withFilters(active, q, validOn, comercioId), pageable);

		// Obtenemos los IDs de las promociones
		List<Long> ids = page.getContent().stream().map(Promotion::getId).toList();

		// Los ids ya salen de la página filtrada por comercio, así que no hace falta filtrar de nuevo
		Map<Long, Promotion> details = ids.isEmpty()
				? Map.of()
				: promotions.findDetailsByIds(ids).stream()
				.collect(Collectors.toMap(Promotion::getId, Function.identity(), (first, second) -> first));

		// Se respeta el orden de la pagina
		List<PromotionResponse> content = ids.stream()
				.map(details::get)
				.filter(Objects::nonNull)
				.map(this::toResponse)
				.toList();

		return new PageResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages());
	}

	@Transactional(readOnly = true)
	public PromotionResponse get(Long id, Long comercioId) {
		return toResponse(require(id, comercioId));
	}

	@Transactional
	public PromotionResponse create(PromotionRequest request, Long comercioId) {
		Set<ServiceOffering> found = validate(request, comercioId);

		Promotion promotion = new Promotion();
		promotion.setComercio(comercio.getReferenceById(comercioId));
		promotion.setActive(true);
		apply(promotion, request, found);
		return toResponse(promotions.save(promotion));
	}

	@Transactional
	public PromotionResponse update(Long id, PromotionRequest request, Long comercioId) {
		Promotion promotion = require(id, comercioId);
		Set<ServiceOffering> found = validate(request, comercioId);
		apply(promotion, request, found);
		return toResponse(promotion);
	}

	@Transactional
	public PromotionResponse setActive(Long id, ActiveRequest request, Long comercioId) {
		Promotion promotion = require(id, comercioId);
		promotion.setActive(request.active());
		return toResponse(promotion);
	}

	// MÉTODOS PRIVADOS

	private Promotion require(Long id, Long comercioId) {
		return promotions.findDetailByIdAndComercioId(id, comercioId)
				.orElseThrow(() -> ApiException.notFound("PROMOTION_NOT_FOUND", "La promoción no existe."));
	}

	/**
	 * Validamos los servicios y horarios que abarcan las promociones
	 *
	 * @param request Datos de la promoción
	 * @return Retornamos los servicios obtenidos
	 */
	private Set<ServiceOffering> validate(PromotionRequest request, Long comercioId) {
		// Validación del horario de finalización y del porcentaje de descuento
		if (request.endsOn().isBefore(request.startsOn())) {
			throw invalid("la fecha de fin no puede ser anterior a la de inicio");
		}
		if (request.discountType() == DiscountType.PERCENT && request.discountValue().compareTo(HUNDRED) > 0) {
			throw invalid("el porcentaje de descuento no puede superar 100");
		}

		// Validación de horarios
		boolean hasStart = request.startTime() != null;
		boolean hasEnd = request.endTime() != null;
		if (hasStart != hasEnd) {
			throw invalid("la franja horaria necesita hora de inicio y de fin");
		}
		if (hasStart && !request.endTime().isAfter(request.startTime())) {
			throw invalid("la hora de fin de la franja debe ser posterior a la de inicio");
		}

		// Verificamos los valores enteros de los dias de la semana
		if (request.weekdays() != null) {
			for (Integer weekday : request.weekdays()) {
				if (weekday == null || weekday < 1 || weekday > 7) {
					throw invalid("los dias deben estar entre 1 (lunes) y 7 (domingo)");
				}
			}
		}

		// Verificamos que los servicios no sean nulos
		if (request.serviceIds() == null || request.serviceIds().isEmpty()) {
			return Set.of();
		}

		// Obtenemos el ID de los servicios de la request
		Set<Long> ids = request.serviceIds().stream().filter(Objects::nonNull).collect(Collectors.toSet());
		if (ids.isEmpty()) {
			return Set.of();
		}

		// Solo servicios del comercio del token
		Set<ServiceOffering> found = new HashSet<>(services.findAllByIdInAndComercioId(ids, comercioId));

		// Si falta alguno, o no existe o es de otro comercio: mismo error en ambos casos
		if (found.size() != ids.size()) {
			throw invalid("alguno de los servicios indicados no existe");
		}

		// Retornamos todos los sevicios encontrados
		return found;
	}

	/**
	 * Establecimiento de los valores de la promoción
	 *
	 * @param promotion Entidad de la promoción a la que se le asignan los datos
	 * @param request Los datos para establecer a la promoción
	 * @param found Servicios
	 */
	private void apply(Promotion promotion, PromotionRequest request, Set<ServiceOffering> found) {
		// Establecemos los valores a la promoción
		promotion.setName(request.name().trim());
		promotion.setDiscountType(request.discountType());
		promotion.setDiscountValue(request.discountValue().setScale(2, RoundingMode.HALF_UP));
		promotion.setStartsOn(request.startsOn());
		promotion.setEndsOn(request.endsOn());
		promotion.setStartTime(request.startTime());
		promotion.setEndTime(request.endTime());

		// Agregamos los días que dura la promoción
		promotion.getWeekdays().clear();
		if (request.weekdays() != null) {
			promotion.getWeekdays().addAll(request.weekdays());
		}

		// Establecemos los servicios a los que aplican esta promoción
		promotion.getServices().clear();
		promotion.getServices().addAll(found);
	}

	private PromotionResponse toResponse(Promotion promotion) {
		List<Integer> weekdays = promotion.getWeekdays().stream().sorted().toList();
		List<Long> serviceIds = promotion.getServices().stream()
				.map(ServiceOffering::getId)
				.sorted()
				.toList();
		return new PromotionResponse(promotion.getId(), promotion.getName(), promotion.getDiscountType(),
				promotion.getDiscountValue(), promotion.getStartsOn(), promotion.getEndsOn(),
				promotion.getStartTime(), promotion.getEndTime(), weekdays, serviceIds, promotion.isActive());
	}

	private ApiException invalid(String reason) {
		return new ApiException("INVALID_PROMOTION", HttpStatus.valueOf(422),
				"Promoción inválida: " + reason + ".");
	}
}
