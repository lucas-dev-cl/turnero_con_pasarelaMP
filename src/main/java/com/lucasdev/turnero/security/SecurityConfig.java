package com.lucasdev.turnero.security;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Configuración principal de seguridad de Spring Security para la aplicación.
 * 
 * <p><b>Responsabilidades de esta clase:</b></p>
 * <ul>
 *   <li>Configurar los beans necesarios para JWT (encoder, decoder, clave secreta)</li>
 *   <li>Definir la cadena de filtros de seguridad (SecurityFilterChain)</li>
 *   <li>Especificar qué endpoints requieren autenticación</li>
 *   <li>Configurar cómo Spring Security maneja tokens JWT</li>
 * </ul>
 * 
 * <p><b>Sobre los beans JWT:</b></p>
 * <p>Los beans {@code jwtEncoder} y {@code jwtDecoder} son implementaciones de Spring Security
 * (NimbusJwtEncoder y NimbusJwtDecoder) que REEMPLAZAN cientos de líneas de código manual.
 * Estas implementaciones manejan automáticamente:</p>
 * <ul>
 *   <li>Serialización/deserialización de tokens JWT</li>
 *   <li>Firma y verificación HMAC-SHA256</li>
 *   <li>Validación de expiración y estructura del token</li>
 *   <li>Extracción de claims y colocación en el SecurityContext</li>
 * </ul>
 * 
 * <p><b>Sobre CORS:</b></p>
 * <p>CORS está configurado para permitir peticiones desde el frontend.\n
 * Actualmente permite: localhost:3000, localhost:5173, localhost:8080 (puertos comunes de React/Vue).\n
 * Cuando definas el frontend, actualiza los orígenes en el bean {@code corsConfigurationSource}.</p>
 * 
 * <p><b>Sobre OAuth2 Resource Server:</b></p>
 * <p>NO es para autenticación con Google/Facebook. OAuth2 tiene dos roles:</p>
 * <ul>
 *   <li><b>OAuth2 Client:</b> Para autenticación con proveedores externos (Google, GitHub, etc.)</li>
 *   <li><b>OAuth2 Resource Server:</b> Para validar tokens JWT (lo que usamos aquí)</li>
 * </ul>
 * <p>Aquí usamos {@code oauth2ResourceServer().jwt()} para que Spring Security valide\n
 * nuestros tokens JWT propios. No hay integración con proveedores OAuth2 externos.</p>
 * 
 * <p><b>Sobre OncePerRequestFilter:</b></p>
 * <p>NO es necesario implementar un OncePerRequestFilter manual porque
 * {@code oauth2ResourceServer().jwt()} de Spring Security agrega automáticamente
 * los filtros necesarios (JwtAuthenticationFilter) que:</p>
 * <ul>
 *   <li>Extraen el token del header Authorization</li>
 *   <li>Validan la firma usando JwtDecoder</li>
 *   <li>Verifican que no esté expirado</li>
 *   <li>Convierten el token en un Authentication object</li>
 *   <li>Lo almacenan en el SecurityContext</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	/**
	 * Crea la clave secreta usada para firmar y verificar tokens JWT.
	 * 
	 * <p>Esta clave se obtiene de application.properties:
	 * <pre>turnero.security.jwt-secret=mi-clave-secreta-muy-larga</pre></p>
	 * 
	 * <p>La clave debe ser:
	 * <ul>
	 *   <li>Lo suficientemente larga (mínimo 256 bits para HS256)</li>
	 *   <li>Mantenerse en secreto (nunca commit al repo)</li>
	 *   <li>Compartida solo entre servicios que generan/validan tokens</li>
	 * </ul></p>
	 * 
	 * @param secret Clave secreta desde configuración
	 * @return SecretKey para HMAC-SHA256
	 */
	@Bean
	public SecretKey jwtSecretKey(@Value("${turnero.security.jwt-secret}") String secret) {
		return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

	/**
	 * Bean que decodifica y valida tokens JWT entrantes.
	 * 
	 * <p>Este bean es usado automáticamente por Spring Security cuando llega
	 * un request con header {@code Authorization: Bearer <token>}. Realiza:</p>
	 * <ul>
	 *   <li>Verificación de la firma HMAC-SHA256 usando la clave secreta</li>
	 *   <li>Validación de que el token no esté expirado</li>
	 *   <li>Extracción de todos los claims del token</li>
	 *   <li>Conversión a un objeto Jwt de Spring Security</li>
	 * </ul>
	 * 
	 * <p><b>¿Por qué no necesitamos extraer claims manualmente?</b></p>
	 * <p>Porque este decoder lo hace internamente y Spring Security convierte
	 * el Jwt en un JwtAuthenticationToken que contiene los claims accesibles vía
	 * {@code SecurityContextHolder.getContext().getAuthentication()}</p>
	 * 
	 * @param jwtSecretKey Clave secreta para verificar la firma
	 * @return JwtDecoder configurado con HMAC-SHA256
	 */
	@Bean
	public JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
		return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
	}

	/**
	 * Bean que codifica y firma tokens JWT salientes.
	 * 
	 * <p>Usado por {@link JwtService} para generar nuevos tokens. Realiza:</p>
	 * <ul>
	 *   <li>Serialización de los claims a formato JWT</li>
	 *   <li>Construcción del header JWS con algoritmo HS256</li>
	 *   <li>Firma del token usando la clave secreta HMAC-SHA256</li>
	 *   <li>Generación del string JWT final (header.payload.signature)</li>
	 * </ul>
	 * 
	 * @param jwtSecretKey Clave secreta para firmar el token
	 * @return JwtEncoder configurado con la clave secreta
	 */
	@Bean
	public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
	}

	/**
	 * Encoder para hashear contraseñas de usuarios.
	 * 
	 * <p>Usa BCrypt que incluye:
	 * <ul>
	 *   <li>Salt automático (cada hash tiene salt único)</li>
	 *   <li>Factor de trabajo configurable (cost factor)</li>
	 *   <li>Resistencia a rainbow tables y brute force</li>
	 * </ul></p>
	 * 
	 * <p>Usado en {@link AuthService} para verificar contraseñas durante el login.</p>
	 * 
	 * @return BCryptPasswordEncoder
	 */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/**
	 * Configura CORS (Cross-Origin Resource Sharing) para permitir peticiones desde el frontend.
	 * 
	 * <p><b>Configuración actual:</b></p>
	 * <ul>
	 *   <li>Orígenes permitidos: localhost:3000, localhost:5173, localhost:8080 (React/Vue dev servers)</li>
	 *   <li>Métodos HTTP permitidos: GET, POST, PUT, DELETE, PATCH, OPTIONS</li>
	 *   <li>Headers permitidos: Authorization, Content-Type, Accept</li>
	 *   <li>Credentials: Habilitados (para enviar cookies/tokens)</li>
	 * </ul>
	 * 
	 * <p><b>Cuando definas el frontend:</b></p>
	 * <p>Actualiza la lista de orígenes en {@code allowedOrigins} agregando la URL de producción.</p>
	 * 
	 * @return CorsConfigurationSource con la configuración de CORS
	 */
	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		
		// Orígenes permitidos (agrega aquí la URL de tu frontend en producción)
		configuration.setAllowedOrigins(java.util.List.of(
			"http://localhost:3000",    // React default
			"http://localhost:5173",    // Vite default
			"http://localhost:8080",    // Angular default
			"http://127.0.0.1:3000",
			"http://127.0.0.1:5173",
			"http://127.0.0.1:8080"
		));
		
		// Métodos HTTP permitidos
		configuration.setAllowedMethods(java.util.List.of(
			"GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
		));
		
		// Headers permitidos en las peticiones
		configuration.setAllowedHeaders(java.util.List.of(
			"Authorization",
			"Content-Type",
			"Accept"
		));
		
		// Permitir credentials (cookies, authorization headers)
		configuration.setAllowCredentials(true);
		
		// Exponer headers específicos al frontend
		configuration.setExposedHeaders(java.util.List.of(
			"Authorization"
		));
		
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);
		return source;
	}

	/**
	 * Configura la cadena de filtros de seguridad de Spring Security.
	 * 
	 * <p><b>Configuraciones aplicadas:</b></p>
	 * <ul>
	 *   <li><b>CSRF deshabilitado:</b> No necesario para API REST stateless con JWT</li>
	 *   <li><b>Session STATELESS:</b> No se usan sesiones HTTP, todo via JWT</li>
	 *   <li><b>Authorization:</b> Solo /api/v1/admin/** requiere autenticación</li>
	 *   <li><b>OAuth2 Resource Server:</b> Habilita validación automática de JWT</li>
	 * </ul>
	 * 
	 * <p><b>Flujo de autenticación con JWT:</b></p>
	 * <ol>
	 *   <li>Request llega con header Authorization: Bearer <token></li>
	 *   <li>Filtro JwtAuthenticationFilter (agregado por oauth2ResourceServer) intercepta</li>
	 *   <li>Usa JwtDecoder para validar firma y extraer claims</li>
	 *   <li>Si válido, crea JwtAuthenticationToken con los datos del usuario</li>
	 *   <li>Almacena en SecurityContext para el resto del request</li>
	 *   <li>authorizeHttpRequests verifica si el usuario tiene acceso al endpoint</li>
	 * </ol>
	 * 
	 * <p><b>Endpoints protegidos:</b></p>
	 * <ul>
	 *   <li>{@code /api/v1/admin/**} - Requiere autenticación JWT válida</li>
	 *   <li>Todos los demás - Públicos (permitAll)</li>
	 * </ul>
	 * 
	 * @param http Objeto HttpSecurity de Spring Security para configurar la cadena
	 * @return SecurityFilterChain configurada
	 * @throws Exception Si hay error en la configuración
	 */
	@Bean
	@Order(1)
	public SecurityFilterChain adminFilterChain(HttpSecurity http) throws Exception {
		AuthenticationEntryPoint unauthorized = (request, response, ex) ->
				writeError(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Se requiere autenticación");

		http
				.securityMatcher("/api/v1/admin/**") // esta cadena solo atiende admin
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
				.oauth2ResourceServer(oauth2 -> oauth2
						.jwt(Customizer.withDefaults())
						.authenticationEntryPoint(unauthorized))
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint(unauthorized)
						.accessDeniedHandler((request, response, ex) -> writeError(response, HttpStatus.FORBIDDEN,
								"FORBIDDEN", "No autorizado")));
		return http.build();
	}

	@Bean
	@Order(2)
	public SecurityFilterChain publicFilterChain(HttpSecurity http) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll()); // sin resource server
		return http.build();
	}

	/**
	 * Escribe una respuesta de error en formato JSON personalizado.
	 * 
	 * <p>Usado por los handlers de excepciones para devolver errores
	 * consistentes en lugar de las respuestas por defecto de Spring Security.</p>
	 * 
	 * @param response HttpServletResponse donde escribir el error
	 * @param status Código HTTP (401 UNAUTHORIZED, 403 FORBIDDEN)
	 * @param code Código de error para el cliente
	 * @param message Mensaje descriptivo del error
	 * @throws java.io.IOException Si hay error escribiendo la respuesta
	 */
	private void writeError(HttpServletResponse response, HttpStatus status, String code, String message)
			throws java.io.IOException {
		response.setStatus(status.value());
		response.setContentType("application/json");
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
	}
}
