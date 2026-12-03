package com.lucasdev.turnero.error;

/** Regla de negocio: el turno no admite este pago. */
public class PagoNoPermitidoException extends RuntimeException {

    public PagoNoPermitidoException(String mensaje) {
        super(mensaje);
    }
}
