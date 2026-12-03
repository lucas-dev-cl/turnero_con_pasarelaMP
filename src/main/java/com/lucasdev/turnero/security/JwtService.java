package com.lucasdev.turnero.security;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import com.lucasdev.turnero.dto.auth.TokenResponse;

/**
 * Servicio para la generación de tokens JWT (JSON Web Tokens).
 * 
 * <p>Este servicio se encarga únicamente de CREAR tokens JWT. La validación,
 * extracción de claims y verificación de firma NO se implementan aquí porque
 * Spring Security las maneja automáticamente a través del bean {@link org.springframework.security.oauth2.jwt.JwtDecoder
 * configurado en {@link SecurityConfig}.</p>
 * 
 * <p><b>¿Por qué solo tiene método de creación?</b></p>
 * <ul>
 *   <li>Spring Security OAuth2 Resource Server intercepta cada request con JWT</li>
 *   <li>Usa el JwtDecoder para validar la firma y extraer los claims automáticamente</li>
 *   <li>Coloca la información del usuario en el SecurityContext</li>
 *   <li>No necesitamos extraer claims manualmente en nuestro código</li>
 * </ul>
 * 
 * <p><b>Flujo completo:</b></p>
 * <ol>
 *   <li>Cliente hace login → AuthService valida credenciales</li>
 *   <li>AuthService llama a este método issue() para generar el token</li>
 *   <li>Cliente envía el token en header Authorization: Bearer <token></li>
 *   <li>Spring Security usa JwtDecoder para validar y extraer datos</li>
 *   <li>Si válido, el request procede con autenticación establecida</li>
 * </ol>
 */
@Component
public class JwtService {

	/**
	 * Encoder de Spring Security que maneja la codificación y firma del JWT.
	 * Este bean (NimbusJwtEncoder) encapsula toda la lógica de:
	 * - Serialización del token a formato JWT
	 * - Firma con la clave secreta usando HMAC-SHA256
	 * - Construcción del header JWS (JSON Web Signature)
	 */
	private final JwtEncoder encoder;
	
	/**
	 * Identificador del emisor del token (issuer claim).
	 * Por defecto: "turnero". Configurable via application.properties:
	 * turnero.security.jwt-issuer
	 */
	private final String issuer;
	
	/**
	 * Tiempo de expiración del token en minutos.
	 * Por defecto: 480 minutos (8 horas). Configurable via application.properties:
	 * turnero.security.jwt-expiration-minutes
	 */
	private final long expirationMinutes;

	/**
	 * Generador de números aleatorios para refresh tokens.
	 */
	private final SecureRandom random = new SecureRandom();

	/**
	 * Constructor que inyecta las dependencias necesarias.
	 * 
	 * @param encoder Bean de Spring Security para codificar JWT (configurado en SecurityConfig)
	 * @param issuer Identificador del emisor del token
	 * @param expirationMinutes Tiempo de vida del token en minutos
	 */
	public JwtService(JwtEncoder encoder,
			@Value("${turnero.security.jwt-issuer:turnero}") String issuer,
			@Value("${turnero.security.jwt-expiration-minutes:480}") long expirationMinutes) {
		this.encoder = encoder;
		this.issuer = issuer;
		this.expirationMinutes = expirationMinutes;
	}

	/**
	 * Genera un refresh token aleatorio y seguro.
	 *
	 * <p>El refresh token es un string aleatorio codificado en Base64 URL-safe
	 * que se usa para obtener nuevos access tokens sin requerir login nuevamente.</p>
	 *
	 * @return Refresh token de 32 bytes aleatorios
	 */
	private String generateRefreshToken() {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/**
	 * Genera un nuevo token JWT para el subject especificado.
	 *
	 * <p>El token contiene los siguientes claims:</p>
	 * <ul>
	 *   <li><b>iss</b> (issuer): Identificador de quién emitió el token</li>
	 *   <li><b>sub</b> (subject): Email del usuario (identificador único)</li>
	 *   <li><b>iat</b> (issued at): Timestamp de cuándo se creó</li>
	 *   <li><b>exp</b> (expiration): Timestamp de cuándo expira</li>
	 *   <li><b>scope</b>: Rol/permisos del usuario (actualmente fijo a "ADMIN")</li>
	 *   <li><b>comercioId</b>: ID del comercio al que pertenece el usuario</li>
	 * </ul>
	 *
	 * <p><b>Nota sobre la firma:</b> La firma HMAC-SHA256 se aplica automáticamente
	 * por el JwtEncoder usando la clave secreta configurada. No necesitamos
	 * implementar la lógica de firma manualmente.</p>
	 *
	 * @param subject Email del usuario (será el identificador en el token)
	 * @param comercioId ID del comercio al que pertenece el usuario
	 * @return TokenResponse con el token JWT generado, refresh token, tipo "Bearer" y tiempo de expiración en segundos
	 */
	public TokenResponse issue(String subject, Long comercioId) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.subject(subject)
				.issuedAt(now)
				.expiresAt(now.plusSeconds(expirationMinutes * 60))
				.claim("scope", "ADMIN")
				.claim("comercioId", comercioId)
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		String refreshToken = generateRefreshToken();
		return new TokenResponse(token, refreshToken, "Bearer", expirationMinutes * 60);
	}
}
