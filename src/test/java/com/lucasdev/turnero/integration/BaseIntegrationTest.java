package com.lucasdev.turnero.integration;

import static io.restassured.RestAssured.given;

import java.math.BigDecimal;
import java.util.UUID;

import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.domain.setting.BusinessSettings;
import com.lucasdev.turnero.domain.user.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.lucasdev.turnero.dto.auth.LoginRequest;
import com.lucasdev.turnero.dto.auth.TokenResponse;
import com.lucasdev.turnero.repo.user.AppUserRepository;
import com.lucasdev.turnero.repo.setting.BusinessSettingsRepository;
import com.lucasdev.turnero.repo.customer.CustomerRepository;
import com.lucasdev.turnero.repo.barber.ServiceRepository;
import com.lucasdev.turnero.repo.barber.BarberRepository;
import com.lucasdev.turnero.repo.barber.WorkingHoursRepository;
import com.lucasdev.turnero.repo.barber.BarberServiceRepository;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.barber.TimeOffRepository;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;

/**
 * Clase base para tests de integración.
 * 
 * <p>Configura Testcontainers para PostgreSQL, RestAssured para API testing,
 * y proporciona métodos utilitarios para autenticación y limpieza de datos.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class BaseIntegrationTest {

	@Container
	static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
			.withDatabaseName("turnero_test")
			.withUsername("test")
			.withPassword("test");

	@LocalServerPort
	protected int port;

	@Autowired
	protected AppUserRepository appUserRepository;
	@Autowired
	protected BusinessSettingsRepository businessSettingsRepository;
	@Autowired
	protected CustomerRepository customerRepository;
	@Autowired
	protected ServiceRepository serviceRepository;
	@Autowired
	protected BarberRepository barberRepository;
	@Autowired
	protected WorkingHoursRepository workingHoursRepository;
	@Autowired
	protected BarberServiceRepository barberServiceRepository;
	@Autowired
	protected AppointmentRepository appointmentRepository;
	@Autowired
	protected TimeOffRepository timeOffRepository;

	@DynamicPropertySource
	static void configureProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
		registry.add("turnero.security.jwt-secret", () -> "test-secret-key-for-integration-tests-must-be-at-least-256-bits-long");
	}

	@BeforeEach
	void setUp() {
		RestAssured.baseURI = "http://localhost";
		RestAssured.port = port;
		cleanDatabase();
	}

	protected void cleanDatabase() {
		timeOffRepository.deleteAll();
		appointmentRepository.deleteAll();
		barberServiceRepository.deleteAll();
		workingHoursRepository.deleteAll();
		barberRepository.deleteAll();
		serviceRepository.deleteAll();
		customerRepository.deleteAll();
		businessSettingsRepository.deleteAll();
		appUserRepository.deleteAll();
	}

	/**
	 * Obtiene un token JWT de autenticación para el admin.
	 * 
	 * @return Token JWT
	 */
	protected String getAdminToken() {
		// Crear usuario admin para tests
		if (appUserRepository.findByEmailIgnoreCase("admin@turnero.com").isEmpty()) {
			AppUser admin = new AppUser();
			admin.setEmail("admin@turnero.com");
			admin.setPasswordHash("$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"); // "password"
			appUserRepository.save(admin);
		}

		LoginRequest loginRequest = new LoginRequest("admin@turnero.com", "password");
		return given()
				.contentType(ContentType.JSON)
				.body(loginRequest)
				.when()
				.post("/api/v1/auth/login")
				.then()
				.statusCode(200)
				.extract()
				.as(TokenResponse.class)
				.accessToken();
	}

	/**
	 * Crea un servicio de prueba.
	 */
	protected ServiceOffering createTestService(String name, int duration, int price) {
		ServiceOffering service = new ServiceOffering();
		service.setName(name);
		service.setDurationMin(duration);
		service.setPrice(BigDecimal.valueOf(price));
		service.setActive(true);
		return serviceRepository.save(service);
	}

	/**
	 * Crea un barbero de prueba.
	 */
	protected Barber createTestBarber(String name) {
		Barber barber = new Barber(name);
		barber.setActive(true);
		return barberRepository.save(barber);
	}

	/**
	 * Crea configuración de negocio de prueba.
	 */
	protected BusinessSettings createTestSettings() {
		BusinessSettings settings = new BusinessSettings();
		settings.setSlotIntervalMin(15);
		settings.setMinNoticeMin(60);
		settings.setMaxDaysAhead(30);
		settings.setCancelNoticeMin(120);
		return businessSettingsRepository.save(settings);
	}

	/**
	 * Genera un UUID de prueba.
	 */
	protected UUID randomUuid() {
		return UUID.randomUUID();
	}
}
