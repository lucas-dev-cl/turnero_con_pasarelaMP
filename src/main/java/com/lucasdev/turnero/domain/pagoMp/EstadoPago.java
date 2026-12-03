package com.lucasdev.turnero.domain.pagoMp;

/** Estado de un pago en nuestro sistema, independiente de la pasarela. */
public enum EstadoPago {
    /** Creado, esperando que el cliente pague. */
    PENDIENTE,
    /** Pago acreditado. */
    APROBADO,
    /** El intento de pago falló. */
    RECHAZADO,
    /** Se canceló o venció sin pagarse. */
    CANCELADO,
    /** Se devolvió el total al cliente. */
    REEMBOLSADO;

    /**
     * Indica si se puede pasar de este estado a otro. Evita que un aviso
     * atrasado pise un pago ya aprobado o reembolsado.
     *
     * @param nuevo estado al que se quiere pasar
     * @return true si el cambio es válido
     */
    public boolean puedePasarA(EstadoPago nuevo) {
        if (nuevo == this || nuevo == PENDIENTE) {
            return false;
        }
        return switch (this) {
            case APROBADO -> nuevo == REEMBOLSADO;
            case REEMBOLSADO -> false;
            default -> true;
        };
    }
}
