package com.lucasdev.turnero.web.promotion;

import java.net.URI;
import java.time.LocalDate;

import com.lucasdev.turnero.web.Pageables;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.dto.appointment.ActiveRequest;
import com.lucasdev.turnero.dto.PageResponse;
import com.lucasdev.turnero.dto.promotion.PromotionRequest;
import com.lucasdev.turnero.dto.promotion.PromotionResponse;
import com.lucasdev.turnero.service.promotion.PromotionService;

import jakarta.validation.Valid;

/**
 * Promociones de descuento. Las promociones no se borran: se desactivan.
 *
 * <ul>
 *   <li>GET /promotions - Listado paginado con filtros</li>
 *   <li>GET /promotions/{id} - Detalle</li>
 *   <li>POST /promotions - Alta (nace activa)</li>
 *   <li>PUT /promotions/{id} - Edición</li>
 *   <li>PATCH /promotions/{id}/active - Activar/desactivar</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/admin/promotions")
public class AdminPromotionController {

	private final PromotionService promotions;

	public AdminPromotionController(PromotionService promotions) {
		this.promotions = promotions;
	}

	@GetMapping
	public PageResponse<PromotionResponse> search(
			@RequestParam(required = false) Boolean active,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate validOn,
			@RequestParam(defaultValue = "0") Integer page,
			@RequestParam(defaultValue = "20") Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal Jwt jwt) {
		Pageable pageable = Pageables.of(page, size, sort, "startsOn,desc");
		return promotions.search(active, q, validOn, pageable, jwt.getClaim("comercioId"));
	}

	@GetMapping("/{id}")
	public PromotionResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		return promotions.get(id, jwt.getClaim("comercioId"));
	}

	@PostMapping
	public ResponseEntity<PromotionResponse> create(
			@Valid @RequestBody PromotionRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		PromotionResponse created = promotions.create(request, jwt.getClaim("comercioId"));
		return ResponseEntity.created(URI.create("/api/v1/admin/promotions/" + created.id())).body(created);
	}

	@PutMapping("/{id}")
	public PromotionResponse update(
			@PathVariable Long id,
			@Valid @RequestBody PromotionRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return promotions.update(id, request, jwt.getClaim("comercioId"));
	}

	@PatchMapping("/{id}/active")
	public PromotionResponse setActive(
			@PathVariable Long id,
			@Valid @RequestBody ActiveRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		return promotions.setActive(id, request, jwt.getClaim("comercioId"));
	}
}
