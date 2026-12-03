package com.lucasdev.turnero.service.comercio;

/** Lo que OAuth necesita saber de comercios. Hay que implementarlo. */
public interface ComercioAcceso {

    /** Indica si el usuario logueado es dueño del comercio. */
    boolean esDueno(String usuario, Long comercioId);

    /** Devuelve el comercio al que pertenece un turno. */
    Long comercioIdDelTurno(Long turnoId);

    /** Obtiene el comercioId del usuario autenticado desde el JWT. */
    Long obtenerComercioIdAutenticado();

    /** Verifica que el usuario autenticado pertenezca al comercio especificado. */
    void verificarAccesoComercio(Long comercioId);
}
