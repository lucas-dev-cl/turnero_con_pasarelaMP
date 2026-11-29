package com.lucasdev.turnero.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.user.AppUser;
import com.lucasdev.turnero.dto.auth.LoginRequest;
import com.lucasdev.turnero.dto.auth.TokenResponse;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.user.AppUserRepository;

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

	/**
	 * Constructor que inyecta las dependencias necesarias.
	 * 
	 * @param users Repositorio de usuarios
	 * @param passwordEncoder Encoder de contraseñas (BCrypt)
	 * @param jwtService Servicio de generación de JWT
	 */
	public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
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
	 * </ol>
	 * 
	 * @param request LoginRequest con email y contraseña
	 * @return TokenResponse con el JWT generado
	 * @throws ApiException Si las credenciales son inválidas (401 UNAUTHORIZED)
	 */
	@Transactional(readOnly = true)
	public TokenResponse login(LoginRequest request) {
		AppUser user = users.findByEmailIgnoreCase(request.email().trim())
				.orElseThrow(this::invalidCredentials);
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw invalidCredentials();
		}
		return jwtService.issue(user.getEmail());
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
