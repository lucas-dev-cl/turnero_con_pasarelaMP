package com.lucasdev.turnero.service.mp;

import com.lucasdev.turnero.dto.pago.DatosCobro;

/**
 * Puente entre pagos y turnos. Hay que implementarlo con la lógica
 * de turnos del sistema.
 */
public interface TurnoCobro {

    /**
     * Valida que el turno se pueda cobrar y devuelve monto y email.
     *
     * @param turnoId id del turno
     * @return datos para cobrar
     */
    DatosCobro obtenerDatosCobro(Long turnoId);

    /**
     * Marca el turno como pagado.
     *
     * @param turnoId id del turno
     */
    void marcarPagado(Long turnoId);

    /**
     * Reacciona a una devolución del pago.
     *
     * @param turnoId id del turno
     */
    void marcarReembolsado(Long turnoId);
}
