package com.lucasdev.turnero.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import com.lucasdev.turnero.domain.barber.BarberService;
import com.lucasdev.turnero.domain.barber.WorkingHours;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import io.restassured.http.ContentType;

/**
 * Tests de integración para PublicAvailabilityController.
 * 
 * <p>Controlador MÁXIMA PRIORIDAD según Ley de Pareto (80/20):</p>
 * <ul>
 *   <li>Flujo principal: clientes consultan horarios disponibles</li>
 *   <li>Lógica compleja: cálculo de slots, validación de horarios laborales</li>
 *   <li>Alto impacto si falla: clientes no pueden ver horarios para reservar</li>
 * </ul>
 */
class PublicAvailabilityControllerTest extends BaseIntegrationTest {

	@Test
	void shouldReturnAvailabilityForService() {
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

		LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.queryParam("serviceId", service.getId())
				.queryParam("from", monday)
				.queryParam("to", monday.plusDays(1))
				.when()
				.get("/api/v1/availability")
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("serviceId", equalTo(service.getId().intValue()))
				.body("intervalMin", equalTo(15))
				.body("days", notNullValue());
	}

	@Test
	void shouldReturnAvailabilityForSpecificBarber() {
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

		LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.queryParam("serviceId", service.getId())
				.queryParam("from", monday)
				.queryParam("to", monday.plusDays(1))
				.queryParam("barberId", barber.getId())
				.when()
				.get("/api/v1/availability")
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("serviceId", equalTo(service.getId().intValue()));
	}

	@Test
	void shouldReturn404WhenServiceNotFound() {
		// Arrange
		LocalDate from = LocalDate.now();
		LocalDate to = from.plusDays(1);

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.queryParam("serviceId", 99999)
				.queryParam("from", from)
				.queryParam("to", to)
				.when()
				.get("/api/v1/availability")
				.then()
				.statusCode(HttpStatus.NOT_FOUND.value());
	}

	@Test
	void shouldReturn400WhenDateRangeInvalid() {
		// Arrange
		createTestSettings();

		// Act & Assert - to antes de from
		given()
				.contentType(ContentType.JSON)
				.queryParam("serviceId", 1)
				.queryParam("from", LocalDate.now().plusDays(5))
				.queryParam("to", LocalDate.now())
				.when()
				.get("/api/v1/availability")
				.then()
				.statusCode(HttpStatus.BAD_REQUEST.value());
	}

	@Test
	void shouldReturn400WhenDateRangeExceeds7Days() {
		// Arrange
		createTestSettings();

		// Act & Assert - rango mayor a 7 días
		given()
				.contentType(ContentType.JSON)
				.queryParam("serviceId", 1)
				.queryParam("from", LocalDate.now())
				.queryParam("to", LocalDate.now().plusDays(10))
				.when()
				.get("/api/v1/availability")
				.then()
				.statusCode(HttpStatus.BAD_REQUEST.value());
	}

	@Test
	void shouldReturnEmptySlotsWhenBarberHasNoWorkingHours() {
		// Arrange
		createTestSettings();
		var service = createTestService("Corte", 30, 1500);
		var barber = createTestBarber("Juan");
		
		BarberService assignment = new BarberService();
		assignment.setBarber(barber);
		assignment.setService(service);
		assignment.setActive(true);
		barberServiceRepository.save(assignment);

		LocalDate monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));

		// Act & Assert
		given()
				.contentType(ContentType.JSON)
				.queryParam("serviceId", service.getId())
				.queryParam("from", monday)
				.queryParam("to", monday.plusDays(1))
				.when()
				.get("/api/v1/availability")
				.then()
				.statusCode(HttpStatus.OK.value())
				.body("days[0].slots.size()", equalTo(0));
	}
}
