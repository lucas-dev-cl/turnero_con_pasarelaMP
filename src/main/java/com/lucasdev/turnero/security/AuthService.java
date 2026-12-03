package com.lucasdev.turnero.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.user.AppUser;
import com.lucasdev.turnero.dto.auth.LoginRequest;
import com.lucasdev.turnero.dto.auth.TokenResponse;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.user.AppUserRepository;
import com.lucasdev.turnero.service.redis.RedisTokenService;

/**
 * Servicio de autenticación que maneja el flujo de login de usuarios.
 * 
 * <p><b>Responsabilidades:</b></p>
 * <ul>
 *   <li>Validar credenciales (email y contraseña)</li>
 *   <li>Verificar que el usuario exista en la base de datos</li>
 *   <li>Comparar la contraseña ingresada con el hash almacenado</li>
 *   <li>Generar un token JWT si las credenciales son válidas</li>
 * </ul>
 * 
 * <p><b>Flujo de autenticación:</b></p>
 * <ol>
 *   <li>Cliente envía email y contraseña a /api/v1/auth/login</li>
 *   <li>AuthService busca el usuario por email en la base de datos</li>
 *   <li>Si no existe, lanza excepción de credenciales inválidas</li>
 *   <li>Si existe, usa PasswordEncoder para verificar la contraseña</li>
 *   <li>Si la contraseña coincide, llama a JwtService.issue() para generar token</li>
 *   <li>Devuelve el token JWT al cliente</li>
 * </ol>
 * 
 * <p><b>Seguridad:</b></p>
 * <ul>
 *   <li>Las contraseñas NUNCA se almacenan en texto plano</li>
 *   <li>Se usa BCrypt para hashear antes de guardar</li>
 *   <li>La verificación usa BCrypt.matches() que es seguro contra timing attacks</li>
 *   <li>Se devuelve el mismo error si el usuario no existe o si la contraseña es incorrecta
 *       (para evitar enumeración de usuarios)</li>
 * </ul>
 */
@Service
public class AuthService {

	/** Repositorio para acceder a los usuarios en la base de datos. */
	private final AppUserRepository users;
	
	/** Encoder BCrypt para verificar contraseñas hasheadas. */
	private final PasswordEncoder passwordEncoder;
	
	/** Servicio para generar tokens JWT. */
	private final JwtService jwtService;

	/** Servicio para manejar tokens en Redis. */
	private final RedisTokenService redisTokenService;

	/**
	 * Constructor que inyecta las dependencias necesarias.
	 * 
	 * @param users Repositorio de usuarios
	 * @param passwordEncoder Encoder de contraseñas (BCrypt)
	 * @param jwtService Servicio de generación de JWT
	 * @param redisTokenService Servicio de tokens en Redis
	 */
	public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService, RedisTokenService redisTokenService) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.redisTokenService = redisTokenService;
	}

	/**
	 * Autentica a un usuario y genera un token JWT si las credenciales son válidas.
	 * 
	 * <p><b>Proceso de validación:</b></p>
	 * <ol>
	 *   <li>Busca usuario por email (case-insensitive)</li>
	 *   <li>Si no existe, lanza ApiException UNAUTHORIZED</li>
	 *   <li>Si existe, verifica la contraseña usando BCrypt.matches()</li>
	 *   <li>Si la contraseña no coincide, lanza ApiException UNAUTHORIZED</li>
	 *   <li>Si todo es válido, genera JWT con el email como subject</li>
	 *   <li>Guarda el refresh token en Redis</li>
	 * </ol>
	 * 
	 * @param request LoginRequest con email y contraseña
	 * @return TokenResponse con el JWT generado y refresh token
	 * @throws ApiException Si las credenciales son inválidas (401 UNAUTHORIZED)
	 */
	@Transactional(readOnly = true)
	public TokenResponse login(LoginRequest request) {
		AppUser user = users.findByEmailIgnoreCase(request.email().trim())
				.orElseThrow(this::invalidCredentials);
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw invalidCredentials();
		}
		TokenResponse tokenResponse = jwtService.issue(user.getEmail(), user.getComercio().getId());
		// Guardar refresh token en Redis
		redisTokenService.saveUserRefreshToken(user.getId(), tokenResponse.refreshToken());
		return tokenResponse;
	}

	/**
	 * Refresca el access token usando el refresh token.
	 * 
	 * <p><b>Proceso de refresh:</b></p>
	 * <ol>
	 *   <li>Busca el usuario por email</li>
	 *   <li>Verifica que el refresh token en Redis coincida con el proporcionado</li>
	 *   <li>Si coincide, genera un nuevo access token y refresh token</li>
	 *   <li>Actualiza el refresh token en Redis</li>
	 * </ol>
	 * 
	 * @param email Email del usuario
	 * @param refreshToken Refresh token actual
	 * @return TokenResponse con nuevo access token y refresh token
	 * @throws ApiException Si el refresh token es inválido (401 UNAUTHORIZED)
	 */
	@Transactional(readOnly = true)
	public TokenResponse refreshToken(String email, String refreshToken) {
		AppUser user = users.findByEmailIgnoreCase(email.trim())
				.orElseThrow(this::invalidCredentials);
		
		String storedRefreshToken = redisTokenService.getUserRefreshToken(user.getId());
		if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
			throw ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Refresh token inválido o expirado");
		}
		
		TokenResponse tokenResponse = jwtService.issue(user.getEmail(), user.getComercio().getId());
		// Actualizar refresh token en Redis (rotación de tokens)
		redisTokenService.saveUserRefreshToken(user.getId(), tokenResponse.refreshToken());
		return tokenResponse;
	}

	/**
	 * Cierra la sesión del usuario eliminando su refresh token.
	 * 
	 * @param email Email del usuario
	 */
	@Transactional(readOnly = true)
	public void logout(String email) {
		AppUser user = users.findByEmailIgnoreCase(email.trim())
				.orElseThrow(this::invalidCredentials);
		redisTokenService.evictUserRefreshToken(user.getId());
	}

	/**
	 * Crea una excepción de credenciales inválidas.
	 * 
	 * <p><b>Nota de seguridad:</b> Se usa el mismo mensaje de error tanto cuando
	 * el usuario no existe como cuando la contraseña es incorrecta. Esto evita
	 * que atacantes puedan enumerar qué emails están registrados en el sistema.</p>
	 * 
	 * @return ApiException con código 401 UNAUTHORIZED
	 */
	private ApiException invalidCredentials() {
		return ApiException.unauthorized("INVALID_CREDENTIALS", "Email o contraseña incorrectos");
	}
}
