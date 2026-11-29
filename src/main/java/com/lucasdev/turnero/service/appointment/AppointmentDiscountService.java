package com.lucasdev.turnero.service.appointment;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.appointment.AppointmentStatus;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;

/**
 * Descuento manual de un turno y su eliminacion. Solo sobre turnos confirmados y con el turno bloqueado.
 */
@Service
public class AppointmentDiscountService {

	private final AppointmentRepository appointments;

	public AppointmentDiscountService(AppointmentRepository appointments) {
		this.appointments = appointments;
	}

	/**
	 * Reemplaza la promocion por un descuento manual con motivo.
	 */
	@Transactional
	public Appointment applyManual(Long id, BigDecimal amount, String reason) {
		Appointment appointment = requireConfirmedForUpdate(id);
		BigDecimal price = appointment.getPrice() == null ? BigDecimal.ZERO : appointment.getPrice();

		if (amount == null || amount.signum() <= 0) {
			throw new ApiException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST,
					"El monto del descuento debe ser mayor a 0.");
		}
		if (amount.compareTo(price) > 0) {
			throw new ApiException("DISCOUNT_EXCEEDS_PRICE", HttpStatus.valueOf(422),
					"El descuento no puede superar el precio del turno ("
							+ price.setScale(2, RoundingMode.HALF_UP).toPlainString() + ").");
		}
		if (reason == null || reason.isBlank()) {
			throw new ApiException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST,
					"El motivo del descuento es obligatorio.");
		}

		// Con descuento manual no hay promocion asociada
		appointment.setPromotion(null);
		appointment.setDiscountAmount(amount.setScale(2, RoundingMode.HALF_UP));
		appointment.setDiscountReason(reason.trim());
		return appointment;
	}

	/**
	 * Quita cualquier descuento del turno.
	 */
	@Transactional
	public Appointment clear(Long id) {
		Appointment appointment = requireConfirmedForUpdate(id);
		appointment.setPromotion(null);
		appointment.setDiscountAmount(BigDecimal.ZERO);
		appointment.setDiscountReason(null);
		return appointment;
	}

	private Appointment requireConfirmedForUpdate(Long id) {
		Appointment appointment = appointments.findForUpdate(id)
				.orElseThrow(() -> ApiException.notFound("APPOINTMENT_NOT_FOUND", "El turno no existe"));
		if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
			throw ApiException.conflict("DISCOUNT_NOT_ALLOWED",
					"Solo se puede cambiar el descuento de un turno pendiente.");
		}
		return appointment;
	}
}
