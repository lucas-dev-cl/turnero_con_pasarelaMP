package com.lucasdev.turnero.web.admin;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.dto.PageResponse;
import com.lucasdev.turnero.dto.payout.PayoutAppointmentResponse;
import com.lucasdev.turnero.dto.payout.PayoutDetailResponse;
import com.lucasdev.turnero.dto.payout.PayoutResponse;
import com.lucasdev.turnero.dto.payout.PendingPayoutResponse;
import com.lucasdev.turnero.dto.payout.SettlePayoutRequest;
import com.lucasdev.turnero.service.payout.PayoutService;
import com.lucasdev.turnero.web.Pageables;

import jakarta.validation.Valid;

/**
 * Liquidaciones a los barberos. Todo se resuelve con el comercio del JWT.
 *
 * <ul>
 *   <li>GET /pending - Resumen de lo adeudado por barbero</li>
 *   <li>GET /pending/{barberId}?hasta= - Turnos pendientes de un barbero</li>
 *   <li>POST / - Liquidar (barbero, hasta, metodo, notas)</li>
 *   <li>GET / - Historial paginado, filtrable por barbero</li>
 *   <li>GET /{id} - Detalle con sus turnos</li>
 *   <li>DELETE /{id} - Anular una liquidacion hecha por error</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/admin/payouts")
public class AdminPayoutController {

	private final PayoutService payouts;

	public AdminPayoutController(PayoutService payouts) {
		this.payouts = payouts;
	}

	@GetMapping("/pending")
	public List<PendingPayoutResponse> pending(@AuthenticationPrincipal Jwt jwt) {
		return payouts.pendingSummary(jwt.getClaim("comercioId"));
	}

	@GetMapping("/pending/{barberId}")
	public List<PayoutAppointmentResponse> pendingDetail(
			@PathVariable Long barberId,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
			@AuthenticationPrincipal Jwt jwt) {
		return payouts.pendingDetail(jwt.getClaim("comercioId"), barberId, hasta);
	}

	@PostMapping
	public ResponseEntity<PayoutResponse> settle(
			@Valid @RequestBody SettlePayoutRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		PayoutResponse created = payouts.settle(request, jwt.getClaim("comercioId"));
		return ResponseEntity.created(URI.create("/api/v1/admin/payouts/" + created.id())).body(created);
	}

	@GetMapping
	public PageResponse<PayoutResponse> search(
			@RequestParam(required = false) Long barberId,
			@RequestParam(defaultValue = "0") Integer page,
			@RequestParam(defaultValue = "20") Integer size,
			@RequestParam(required = false) String sort,
			@AuthenticationPrincipal Jwt jwt) {
		Pageable pageable = Pageables.of(page, size, sort, "paidAt,desc");
		return payouts.search(jwt.getClaim("comercioId"), barberId, pageable);
	}

	@GetMapping("/{id}")
	public PayoutDetailResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		return payouts.get(jwt.getClaim("comercioId"), id);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void voidPayout(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		payouts.voidPayout(jwt.getClaim("comercioId"), id);
	}
}
