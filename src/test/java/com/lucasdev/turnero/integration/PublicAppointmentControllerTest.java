package com.lucasdev.turnero.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import com.lucasdev.turnero.domain.barber.BarberService;
import com.lucasdev.turnero.domain.barber.WorkingHours;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.lucasdev.turnero.dto.appointment.CreateAppointmentRequest;

import io.restassured.http.ContentType;

/**
 * Tests de integración para PublicAppointmentController.
 * 
 * <p>Controlador MÁXIMA PRIORIDAD según Ley de Pareto (80/20):</p>
 * <ul>
 *   <li>Flujo principal del negocio: clientes reservan citas</li>
 *   <li>Lógica compleja: validación de horarios, restricciones de ventana</li>
 *   <li>Alto impacto si falla: negocio pierde clientes directamente</li>
 * </ul>
 */
class PublicAppointmentControllerTest extends BaseIntegrationTest {

	@Test
	void shouldCreateAppointmentSuccessfully() {
		// Arrange
		createTestSettings();
		var service = createTestService("Corte", 30, 1500);
		var barber = createTestBarber("Juan");
		
		BarberService assignment = new BarberService();
		assignment.setBarber(barber);
		assignment.setService(service);
		assignment.setActive(true);
		barberServiceRepository.save(assignment);

		var workingHours = new WorkingHours();
		workingHours.setBarber(barber);
		workingHours.setWeekday(1); // Lunes
		workingHours.setStartTime(java.time.LocalTime.of(9, 0));
		workingHours.setEndTime(java.time.LocalTime.of(18, 0));
		workingHoursRepository.save(workingHours);

		OffsetDateTime tomorrow = LocalDate.now().plusDays(1).atTime(10, 0)
				.atZone(ZoneId.of("America/Argentina/Buenos_Aires")).toOffsetDateTime();

		CreateAppointmentRequest request = new CreateAppointmentRequest(
				service.getId(),
				barber.getId(),
				tomorrow,
				"Cliente Test",
				"1199999999",
				"cliente@test.com"
				);

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/appointments")
				.then()
				.statusCode(HttpStatus.CREATED.value())
				.body("id", notNullValue())
				.body("manageToken", notNullValue())
				.body("serviceId", equalTo(service.getId().intValue()))
				.body("barberId", equalTo(barber.getId().intValue()))
				.body("customerName", equalTo("Cliente Test"))
				.body("status", equalTo("COMPLETED"));
	}

	@Test
	void shouldGetAppointmentByToken() {
		// Arrange
		createTestSettings();
		var service = createTestService("Corte", 30, 1500);
		var barber = createTestBarber("Juan");
		
		BarberService assignment = new BarberService();
		assignment.setBarber(barber);
		assignment.setService(service);
		assignment.setActive(true);
		barberServiceRepository.save(assignment);

		var workingHours = new WorkingHours();
		workingHours.setBarber(barber);
		workingHours.setWeekday(1);
		workingHours.setStartTime(java.time.LocalTime.of(9, 0));
		workingHours.setEndTime(java.time.LocalTime.of(18, 0));
		workingHoursRepository.save(workingHours);

		OffsetDateTime tomorrow = LocalDate.now().plusDays(1).atTime(10, 0)
				.atZone(ZoneId.of("America/Argentina/Buenos_Aires")).toOffsetDateTime();

		CreateAppointmentRequest createRequest = new CreateAppointmentRequest(
				service.getId(),
				barber.getId(),
				tomorrow,
				"Cliente Test",
				"1199999999",
				"cliente@test.com"
				);

		String token = given()
				.contentType(ContentType.JSON)
				.body(createRequest)
				.when()
				.post("/api/v1/appointments")
				.then()
				.extract()
				.path("manageToken");

		// Act & Assert
		given()
				.when()
				.get("/api/v1/appointments/manage/" + token)
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("manageToken", equalTo(token))
				.body("customerName", equalTo("Cliente Test"));
	}

	@Test
	void shouldCancelAppointmentByToken() {
		// Arrange
		createTestSettings();
		var service = createTestService("Corte", 30, 1500);
		var barber = createTestBarber("Juan");
		
		BarberService assignment = new BarberService();
		assignment.setBarber(barber);
		assignment.setService(service);
		assignment.setActive(true);
		barberServiceRepository.save(assignment);

		var workingHours = new WorkingHours();
		workingHours.setBarber(barber);
		workingHours.setWeekday(1);
		workingHours.setStartTime(java.time.LocalTime.of(9, 0));
		workingHours.setEndTime(java.time.LocalTime.of(18, 0));
		workingHoursRepository.save(workingHours);

		OffsetDateTime futureDate = LocalDate.now().plusDays(5).atTime(10, 0)
				.atZone(ZoneId.of("America/Argentina/Buenos_Aires")).toOffsetDateTime();

		CreateAppointmentRequest createRequest = new CreateAppointmentRequest(
				service.getId(),
				barber.getId(),
				futureDate,
				"Cliente Test",
				"1199999999",
				"cliente@test.com"
				);

		String token = given()
				.contentType(ContentType.JSON)
				.body(createRequest)
				.when()
				.post("/api/v1/appointments")
				.then()
				.extract()
				.path("manageToken");

		// Act & Assert
		given()
				.when()
				.post("/api/v1/appointments/manage/" + token + "/cancel")
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("status", equalTo("CANCELLED"));
	}

	@Test
	void shouldReturn404WhenTokenNotFound() {
		// Act & Assert
		given()
				.when()
				.get("/api/v1/appointments/manage/" + randomUuid())
				.then()
				.statusCode(HttpStatus.NOT_FOUND.value());
	}

	@Test
	void shouldReturn400WhenCreatingWithInvalidData() {
		// Arrange
		CreateAppointmentRequest request = new CreateAppointmentRequest(
				null,
				null,
				null,
				"",
				null,
				null);

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/appointments")
				.then()
				.statusCode(HttpStatus.BAD_REQUEST.value());
	}
}
