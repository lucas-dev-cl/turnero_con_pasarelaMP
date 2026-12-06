package com.lucasdev.turnero.service.mp;

import com.lucasdev.turnero.domain.appointment.Appointment;
import com.lucasdev.turnero.domain.comercio.Comercio;
import com.lucasdev.turnero.domain.pagoMp.EstadoPago;
import com.lucasdev.turnero.domain.pagoMp.Pago;
import com.lucasdev.turnero.dto.pago.DatosCobro;
import com.lucasdev.turnero.dto.pago.IniciarPagoResponse;
import com.lucasdev.turnero.dto.pago.OrderCreada;
import com.lucasdev.turnero.error.ApiException;
import com.lucasdev.turnero.error.PagoNoPermitidoException;
import com.lucasdev.turnero.repo.appointment.AppointmentRepository;
import com.lucasdev.turnero.repo.comercio.ComercioRepository;
import com.lucasdev.turnero.repo.pago.PagoRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/** Inicia el pago de un turno. */
@Service
public class PagoService {

    private final PagoRepository pagos;
    private final PasarelaPago pasarela;
    private final TurnoCobro turnos;
    private final ComercioRepository comercios;
    private final AppointmentRepository appointment;

    public PagoService(PagoRepository pagos, PasarelaPago pasarela, TurnoCobro turnos,
                       ComercioRepository comercios, AppointmentRepository appointment) {
        this.pagos = pagos;
        this.pasarela = pasarela;
        this.turnos = turnos;
        this.comercios = comercios;
        this.appointment = appointment;
    }

    public IniciarPagoResponse iniciarPorToken(UUID token) {
        Appointment found = appointment.findByManageToken(token)   // 404 si el token no existe
                .orElseThrow(() -> ApiException.notFound("APPOINTMENT_NOT_FOUND", "El turno no existe"));
        return iniciar(found.getId());
    }

    /**
     * Devuelve la URL de pago del turno. Si ya hay un pago pendiente lo reutiliza.
     * No es transaccional a propósito: así no se retiene una conexión a la base
     * mientras se espera a la pasarela.
     *
     * @param turnoId turno a cobrar
     * @return URL de checkout
     * @throws PagoNoPermitidoException si el turno ya está pagado
     */
    public IniciarPagoResponse iniciar(Long turnoId) {
        if (pagos.existsByTurnoIdAndEstado(turnoId, EstadoPago.APROBADO)) {
            throw new PagoNoPermitidoException("El turno ya está pagado");
        }
        DatosCobro datos = turnos.obtenerDatosCobro(turnoId);

        Pago pago = pagos.findByTurnoIdAndEstado(turnoId, EstadoPago.PENDIENTE)
                .orElseGet(() -> {
                    Comercio comercio = comercios.getReferenceById(datos.comercioId());
                    return pagos.save(Pago.pendiente(turnoId, datos.monto(), comercio));
                });

        if (pago.getCheckoutUrl() != null) {
            return new IniciarPagoResponse(pago.getCheckoutUrl());
        }

        // Si el pago no tiene checkout_url, regenerar la idempotency_key para evitar 409
        if (pago.getIdempotencyKey() != null) {
            pago.setIdempotencyKey(UUID.randomUUID());
            pagos.save(pago);
        }

        OrderCreada order = pasarela.crearOrder(pago, datos.emailCliente(), datos.nombreComercio(), datos.nombreServicio(), datos.nombreBarbero());
        pago.asignarOrder(order.orderId(), order.checkoutUrl());
        pagos.save(pago);
        return new IniciarPagoResponse(order.checkoutUrl());
    }
}
