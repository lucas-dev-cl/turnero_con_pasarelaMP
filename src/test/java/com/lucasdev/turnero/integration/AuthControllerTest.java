package com.lucasdev.turnero.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

import com.lucasdev.turnero.domain.user.AppUser;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.lucasdev.turnero.dto.auth.LoginRequest;

import io.restassured.http.ContentType;

/**
 * Tests de integración para AuthController.
 * 
 * <p>Controlador ALTA PRIORIDAD según Ley de Pareto (80/20):</p>
 * <ul>
 *   <li>Flujo de autenticación: acceso al panel admin</li>
 *   <li>Lógica media: validación de credenciales, generación JWT</li>
 *   <li>Impacto alto si falla: nadie puede administrar el sistema</li>
 * </ul>
 */
class AuthControllerTest extends BaseIntegrationTest {

	@Test
	void shouldLoginSuccessfullyWithValidCredentials() {
		// Arrange
		AppUser admin = new AppUser();
		admin.setEmail("admin@turnero.com");
		admin.setPasswordHash("$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"); // "password"
		appUserRepository.save(admin);

		LoginRequest request = new LoginRequest("admin@turnero.com", "password");

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/auth/login")
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("token", notNullValue())
				.body("token.length()", greaterThan(0));
	}

	@Test
	void shouldReturn401WithInvalidEmail() {
		// Arrange
		AppUser admin = new AppUser();
		admin.setEmail("admin@turnero.com");
		admin.setPasswordHash("$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy");
		appUserRepository.save(admin);

		LoginRequest request = new LoginRequest("wrong@email.com", "password");

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/auth/login")
				.then()
				.statusCode(HttpStatus.UNAUTHORIZED.value());
	}

	@Test
	void shouldReturn401WithInvalidPassword() {
		// Arrange
		AppUser admin = new AppUser();
		admin.setEmail("admin@turnero.com");
		admin.setPasswordHash("$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy");
		appUserRepository.save(admin);

		LoginRequest request = new LoginRequest("admin@turnero.com", "wrongpassword");

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/auth/login")
				.then()
				.statusCode(HttpStatus.UNAUTHORIZED.value());
	}

	@Test
	void shouldReturn400WithMissingFields() {
		// Arrange
		LoginRequest request = new LoginRequest(null, null);

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/auth/login")
				.then()
				.statusCode(HttpStatus.BAD_REQUEST.value());
	}

	@Test
	void shouldReturn400WithInvalidEmailFormat() {
		// Arrange
		LoginRequest request = new LoginRequest("invalid-email", "password");

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/auth/login")
				.then()
				.statusCode(HttpStatus.BAD_REQUEST.value());
	}

	@Test
	void shouldReturn401WhenUserDoesNotExist() {
		// Arrange
		LoginRequest request = new LoginRequest("nonexistent@turnero.com", "password");

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/auth/login")
				.then()
				.statusCode(HttpStatus.UNAUTHORIZED.value());
	}
}
