package com.lucasdev.turnero.service.mp;

/** Fuente de los tokens OAuth de cada comercio. Se implementa al agregar OAuth. */
// Regla práctica: La app pide (lo nuestro); el proveedor te consulta; el usuario aprueba el permiso.
public interface TokenOAuthComercio {

    /**
     * Devuelve el access token vigente del comercio dueño del turno.
     *
     * @param turnoId turno que se cobra o se consulta
     * @return access token sin cifrar
     */
    String accessTokenDelTurno(Long turnoId);
}
