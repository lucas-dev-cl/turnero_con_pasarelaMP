package com.lucasdev.turnero.error;

/** Falla al comunicarse con la pasarela de pago. */
public class PasarelaPagoException extends RuntimeException {

    public PasarelaPagoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
