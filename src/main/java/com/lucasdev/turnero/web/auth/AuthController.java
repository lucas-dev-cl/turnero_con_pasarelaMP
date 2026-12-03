package com.lucasdev.turnero.web.auth;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lucasdev.turnero.dto.auth.LoginRequest;
import com.lucasdev.turnero.dto.auth.RefreshTokenRequest;
import com.lucasdev.turnero.dto.auth.TokenResponse;
import com.lucasdev.turnero.security.AuthService;

import jakarta.validation.Valid;

/**
 * Controlador para autenticación de usuarios administradores.
 * 
 * <p>Endpoints disponibles:</p>
 * <ul>
 *   <li>POST /login - Iniciar sesión con email y contraseña, devuelve token JWT y refresh token</li>
 *   <li>POST /refresh - Refrescar el access token usando el refresh token</li>
 *   <li>POST /logout - Cerrar sesión (invalidar refresh token)</li>
 * </ul>
 * 
 * <p>El token JWT devuelto debe usarse en el header Authorization: Bearer <token>
 * para acceder a los endpoints protegidos de /api/v1/admin/**.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/login")
	public TokenResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}

	@PostMapping("/refresh")
	public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
		return authService.refreshToken(request.email(), request.refreshToken());
	}

	@PostMapping("/logout")
	public void logout(@AuthenticationPrincipal Jwt jwt) {
		authService.logout(jwt.getSubject());
	}
}
