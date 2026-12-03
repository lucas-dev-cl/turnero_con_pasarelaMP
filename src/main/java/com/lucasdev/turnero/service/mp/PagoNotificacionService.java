package com.lucasdev.turnero.service.mp;

import com.lucasdev.turnero.domain.pagoMp.EstadoPago;
import com.lucasdev.turnero.repo.pago.PagoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Actualiza un pago cuando la pasarela avisa que algo cambió. */
@Service
public class PagoNotificacionService {

    private final PagoRepository pagos;
    private final PasarelaPago pasarela;
    private final TurnoCobro turnos;
    private final TransactionTemplate tx;

    public PagoNotificacionService(PagoRepository pagos, PasarelaPago pasarela,
                                   TurnoCobro turnos, TransactionTemplate tx) {
        this.pagos = pagos;
        this.pasarela = pasarela;
        this.turnos = turnos;
        this.tx = tx;
    }

    /**
     * Consulta el estado real de la order (no confía en el cuerpo del aviso) y
     * lo aplica. Es seguro recibir el mismo aviso varias veces.
     *
     * @param orderId id de la order notificada
     */
    public void procesar(String orderId) {
        Long turnoId = pagos.buscarTurnoIdPorOrderId(orderId).orElse(null);
        if (turnoId == null) {
            return; // order ajena o notificación simulada
        }
        EstadoPago nuevo = pasarela.consultarEstado(turnoId, orderId);

        tx.executeWithoutResult(status -> pagos.bloquearPorOrderId(orderId).ifPresent(pago -> {
            if (!pago.cambiarEstado(nuevo)) {
                return;
            }
            if (nuevo == EstadoPago.APROBADO) {
                turnos.marcarPagado(pago.getTurnoId());
            } else if (nuevo == EstadoPago.REEMBOLSADO) {
                turnos.marcarReembolsado(pago.getTurnoId());
            }
        }));
    }
}
