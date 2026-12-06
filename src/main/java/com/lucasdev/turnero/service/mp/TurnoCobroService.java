package com.lucasdev.turnero.service.mp;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.appointment.AppointmentStatus;
import com.lucasdev.turnero.dto.pago.DatosCobro;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.error.PagoNoPermitidoException;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;

/**
 * Implementacion de {@link TurnoCobro} sobre los turnos del sistema.
 *
 * <p>En este dominio COMPLETED es el turno pendiente (reservado, sin cobrar) y
 * CONFIRMED el atendido/cobrado, que es el estado que dispara la comision.</p>
 */
@Service
public class TurnoCobroService implements TurnoCobro {

    private final AppointmentRepository appointments;

    public TurnoCobroService(AppointmentRepository appointments) {
        this.appointments = appointments;
    }

    @Override
    @Transactional(readOnly = true)
    public DatosCobro obtenerDatosCobro(Long turnoId) {
        Appointment turno = require(turnoId);
        if (turno.getStatus() != AppointmentStatus.COMPLETED) {
            throw new PagoNoPermitidoException("El turno ya no se puede cobrar");
        }
        BigDecimal descuento = turno.getDiscountAmount() == null
                ? BigDecimal.ZERO
                : turno.getDiscountAmount();
        BigDecimal monto = turno.getPrice().subtract(descuento).max(BigDecimal.ZERO);
        if (monto.signum() <= 0) {
            throw new PagoNoPermitidoException("El turno no tiene monto a cobrar");
        }
        // Customer todavia no guarda email: se usa el del comercio como pagador.
        return new DatosCobro(monto, turno.getComercio().getDuenoEmail(), turno.getComercio().getId(),
                turno.getComercio().getNombre(), turno.getService().getName(), turno.getBarber().getName());
    }

    @Override
    @Transactional
    public void marcarPagado(Long turnoId) {
        Appointment turno = require(turnoId);
        // Pago repetido o turno ya cerrado: no se toca el estado.
        if (turno.getStatus() != AppointmentStatus.COMPLETED) {
            return;
        }
        turno.setStatus(AppointmentStatus.CONFIRMED);
        // El trigger de la base copia la comision; lo reflejamos para esta sesion.
        turno.setCommissionPct(turno.getBarber().getCommissionPct());
    }

    @Override
    @Transactional
    public void marcarReembolsado(Long turnoId) {
        Appointment turno = require(turnoId);
        if (turno.getStatus() != AppointmentStatus.CONFIRMED) {
            return;
        }
        turno.setStatus(AppointmentStatus.CANCELLED);
        turno.setCommissionPct(null);
    }

    private Appointment require(Long turnoId) {
        return appointments.findById(turnoId)
                .orElseThrow(() -> ApiException.notFound("APPOINTMENT_NOT_FOUND", "El turno no existe"));
    }
}
