package com.lucasdev.turnero.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.appointment.AppointmentStatus;
import com.lucasdev.turnero.domain.barber.Barber;
import com.lucasdev.turnero.domain.barber.ServiceOffering;
import com.lucasdev.turnero.domain.comercio.Comercio;
import com.lucasdev.turnero.domain.customer.Customer;
import com.lucasdev.turnero.mail.EmailMessage;
import com.lucasdev.turnero.mail.EmailSender;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.barber.BarberRepository;
import com.lucasdev.turnero.repo.barber.ServiceRepository;
import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import com.lucasdev.turnero.repo.customer.CustomerRepository;
import com.lucasdev.turnero.service.myappointments.MyAppointmentsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Privacidad de "Ver mis turnos" con el email guardado en el turno
 * ({@code appointment.contact_email}).
 *
 * <p>Corre contra un Postgres real con las migraciones de Flyway (incluida
 * {@code V9}), asi que tambien valida que el esquema y la entidad coincidan. La
 * bandeja es un {@link EmailSender} de prueba: no sale ningun mail.</p>
 *
 * <p>Escenarios cubiertos:</p>
 * <ul>
 *   <li>Mismo telefono con dos emails: cada email ve solo sus turnos.</li>
 *   <li>Email ajeno: no manda nada.</li>
 *   <li>Mismo telefono en otro comercio: no se mezclan los turnos.</li>
 *   <li>El destinatario es el email del turno, no {@code customer.email}.</li>
 * </ul>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers
class MyAppointmentsContactEmailTest {

	@Container
	static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
			.withDatabaseName("turnero_contact_email")
			.withUsername("test")
			.withPassword("test");

	@DynamicPropertySource
	static void datasource(DynamicPropertyRegistry registry) {
		registry.add("spring.datasource.url", postgres::getJdbcUrl);
		registry.add("spring.datasource.username", postgres::getUsername);
		registry.add("spring.datasource.password", postgres::getPassword);
		// El esquema lo crea Flyway: si V9 falta o no coincide, el contexto no arranca.
		registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
	}

	@Autowired
	private MyAppointmentsService myAppointments;
	@Autowired
	private CapturingEmailSender bandeja;
	@Autowired
	private ComercioRepository comercios;
	@Autowired
	private CustomerRepository customers;
	@Autowired
	private BarberRepository barbers;
	@Autowired
	private ServiceRepository services;
	@Autowired
	private AppointmentRepository appointments;

	@BeforeEach
	void vaciarBandeja() {
		bandeja.limpiar();
	}

	@Test
	void cadaEmailVeSoloLosTurnosPedidosConEseEmail() throws InterruptedException {
		Comercio comercio = comercio("Barberia Uno");
		Customer cliente = cliente(comercio, "5492615550001", "primero@correo.com");
		turno(comercio, cliente, "Corte Primero", "primero@correo.com", 1);
		turno(comercio, cliente, "Corte Segundo", "segundo@correo.com", 2);

		myAppointments.requestByEmail(comercio.getSlug(), "primero@correo.com", "5492615550001", "10.0.0.1");

		EmailMessage mensaje = bandeja.esperarUnMail();
		assertThat(mensaje.to()).isEqualTo("primero@correo.com");
		assertThat(mensaje.textBody()).contains("Corte Primero").doesNotContain("Corte Segundo");
	}

	@Test
	void unEmailAjenoNoVeNingunTurno() throws InterruptedException {
		Comercio comercio = comercio("Barberia Dos");
		Customer cliente = cliente(comercio, "5492615550002", "duenio@correo.com");
		turno(comercio, cliente, "Corte Reservado", "duenio@correo.com", 1);

		myAppointments.requestByEmail(comercio.getSlug(), "intruso@correo.com", "5492615550002", "10.0.0.2");

		Thread.sleep(1500);
		assertThat(bandeja.mensajes()).isEmpty();
	}

	@Test
	void otroComercioConElMismoTelefonoNoSeMezcla() throws InterruptedException {
		String telefono = "5492615550003";
		Comercio barberiaA = comercio("Barberia A");
		Comercio barberiaB = comercio("Barberia B");
		turno(barberiaA, cliente(barberiaA, telefono, "comun@correo.com"), "Corte A", "comun@correo.com", 1);
		turno(barberiaB, cliente(barberiaB, telefono, "comun@correo.com"), "Corte B", "comun@correo.com", 2);

		myAppointments.requestByEmail(barberiaB.getSlug(), "comun@correo.com", telefono, "10.0.0.3");

		EmailMessage mensaje = bandeja.esperarUnMail();
		assertThat(mensaje.textBody()).contains("Corte B").doesNotContain("Corte A");
	}

	@Test
	void elDestinatarioEsElEmailDelTurnoYNoElDelCliente() throws InterruptedException {
		Comercio comercio = comercio("Barberia Tres");
		// customer.email queda como el primer email conocido y no se toca.
		Customer cliente = cliente(comercio, "5492615550004", "viejo@correo.com");
		turno(comercio, cliente, "Corte Nuevo", "nuevo@correo.com", 1);

		myAppointments.requestByEmail(comercio.getSlug(), "nuevo@correo.com", "5492615550004", "10.0.0.4");

		EmailMessage mensaje = bandeja.esperarUnMail();
		assertThat(mensaje.to()).isEqualTo("nuevo@correo.com");
	}

	// ---------------------------------------------------------------- fixtures

	private Comercio comercio(String nombre) {
		Comercio comercio = new Comercio(nombre, "dueno-" + UUID.randomUUID() + "@correo.test");
		comercio.setSlug("comercio-" + UUID.randomUUID());
		return comercios.save(comercio);
	}

	private Customer cliente(Comercio comercio, String phone, String email) {
		Customer cliente = new Customer();
		cliente.setName("Cliente " + phone);
		cliente.setPhone(phone);
		cliente.setEmail(email);
		cliente.setComercio(comercio);
		return customers.save(cliente);
	}

	/** Turno pendiente (en este dominio, {@code COMPLETED}) que todavia no empezo. */
	private void turno(Comercio comercio, Customer cliente, String nombreServicio, String contactEmail,
			int diasAdelante) {
		ServiceOffering servicio = new ServiceOffering();
		servicio.setName(nombreServicio);
		servicio.setDurationMin(30);
		servicio.setPrice(BigDecimal.valueOf(1000));
		servicio.setActive(true);
		servicio.setComercio(comercio);
		services.save(servicio);

		Barber barbero = new Barber("Barbero " + nombreServicio);
		barbero.setComercio(comercio);
		barbers.save(barbero);

		OffsetDateTime startsAt = OffsetDateTime.now().plusDays(diasAdelante);
		Appointment turno = new Appointment();
		turno.setComercio(comercio);
		turno.setCustomer(cliente);
		turno.setService(servicio);
		turno.setBarber(barbero);
		turno.setContactEmail(contactEmail);
		turno.setStartsAt(startsAt);
		turno.setEndsAt(startsAt.plusMinutes(30));
		turno.setStatus(AppointmentStatus.COMPLETED);
		turno.setPrice(BigDecimal.valueOf(1000));
		appointments.save(turno);
	}

	// ---------------------------------------------------------------- bandeja

	/**
	 * Bandeja de prueba: reemplaza al {@link EmailSender} real y guarda lo que el
	 * dispatcher asincrono manda, sin salir a la red.
	 */
	@TestConfiguration
	static class BandejaConfig {

		@Bean
		@Primary
		CapturingEmailSender capturingEmailSender() {
			return new CapturingEmailSender();
		}
	}

	static final class CapturingEmailSender implements EmailSender {

		private final List<EmailMessage> messages = new CopyOnWriteArrayList<>();

		@Override
		public void send(EmailMessage message) {
			messages.add(message);
		}

		List<EmailMessage> mensajes() {
			return List.copyOf(messages);
		}

		void limpiar() {
			messages.clear();
		}

		/** Espera (hasta 5 s) el primer mail: el envio corre fuera de la request. */
		EmailMessage esperarUnMail() throws InterruptedException {
			long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
			while (messages.isEmpty() && System.nanoTime() < limite) {
				Thread.sleep(50);
			}
			assertThat(messages).as("el mail deberia haberse encolado").isNotEmpty();
			return messages.get(0);
		}
	}
}
