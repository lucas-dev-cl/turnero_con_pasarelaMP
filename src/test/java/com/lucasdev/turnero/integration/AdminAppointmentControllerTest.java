package com.lucasdev.turnero.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import com.lucasdev.turnero.domain.appointment.AppointmentStatus;
import com.lucasdev.turnero.domain.barber.BarberService;
import com.lucasdev.turnero.domain.barber.WorkingHours;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.lucasdev.turnero.dto.appointment.ChangeStatusRequest;
import com.lucasdev.turnero.dto.appointment.CreateAppointmentRequest;

import io.restassured.http.ContentType;

/**
 * Tests de integración para AdminAppointmentController.
 * 
 * <p>Controlador ALTA PRIORIDAD según Ley de Pareto (80/20):</p>
 * <ul>
 *   <li>Flujo admin: gestión de citas internas</li>
 *   <li>Lógica compleja: cambio de estado, reprogramación sin restricciones</li>
 *   <li>Impacto medio: afecta operaciones internas pero no ingresos directos</li>
 * </ul>
 */
class AdminAppointmentControllerTest extends BaseIntegrationTest {

	@Test
	void shouldCreateAppointmentAsAdmin() {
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

		CreateAppointmentRequest request = new CreateAppointmentRequest(
				service.getId(),
				barber.getId(),
				tomorrow,
				"Cliente Test",
				"1199999999",
				"cliente@test.com"
				);

		String token = getAdminToken();

		// Act & Assert
		given()
				.auth().oauth2(token)
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/admin/appointments")
				.then()
				.statusCode(HttpStatus.CREATED.value())
				.body("id", notNullValue())
				.body("customerName", equalTo("Cliente Test"))
				.body("status", equalTo("COMPLETED"));
	}

	@Test
	void shouldReturn401WhenNotAuthenticated() {
		// Arrange
		CreateAppointmentRequest request = new CreateAppointmentRequest(
				1L,
				1L,
				OffsetDateTime.now(),
				"Cliente",
				"1199999999",
				"cliente@test.com"
				);

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.body(request)
				.when()
				.post("/api/v1/admin/appointments")
				.then()
				.statusCode(HttpStatus.UNAUTHORIZED.value());
	}

	@Test
	void shouldGetAppointmentById() {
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

		String token = getAdminToken();
		Long appointmentId = given()
				.auth().oauth2(token)
				.contentType(ContentType.JSON)
				.body(createRequest)
				.when()
				.post("/api/v1/admin/appointments")
				.then()
				.extract()
				.path("id");

		// Act & Assert
		given()
				.auth().oauth2(token)
				.when()
				.get("/api/v1/admin/appointments/" + appointmentId)
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("id", equalTo(appointmentId.intValue()))
				.body("customerName", equalTo("Cliente Test"));
	}

	@Test
	void shouldChangeAppointmentStatus() {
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

		String token = getAdminToken();
		Long appointmentId = given()
				.auth().oauth2(token)
				.contentType(ContentType.JSON)
				.body(createRequest)
				.when()
				.post("/api/v1/admin/appointments")
				.then()
				.extract()
				.path("id");

		ChangeStatusRequest statusRequest = new ChangeStatusRequest(AppointmentStatus.CONFIRMED);

		// Act & Assert
		given()
				.auth().oauth2(token)
				.contentType(ContentType.JSON)
				.body(statusRequest)
				.when()
				.patch("/api/v1/admin/appointments/" + appointmentId + "/status")
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("status", equalTo("CONFIRMED"));
	}

	@Test
	void shouldSearchAppointmentsWithFilters() {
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

		String token = getAdminToken();
		given()
				.auth().oauth2(token)
				.contentType(ContentType.JSON)
				.body(createRequest)
				.when()
				.post("/api/v1/admin/appointments")
				.then()
				.statusCode(HttpStatus.CREATED.value());

		// Act & Assert
		given()
				.auth().oauth2(token)
				.queryParam("from", LocalDate.now())
				.queryParam("to", LocalDate.now().plusDays(7))
				.when()
				.get("/api/v1/admin/appointments")
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("content.size()", equalTo(1));
	}
}
