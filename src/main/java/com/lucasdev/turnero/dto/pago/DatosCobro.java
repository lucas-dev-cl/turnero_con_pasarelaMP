package com.lucasdev.turnero.dto.pago;

import java.math.BigDecimal;

/**
 * Lo que el modulo de pagos necesita saber de un turno.
 *
 * @param monto        importe a cobrar, calculado en el backend
 * @param emailCliente email del que paga
 * @param comercioId   comercio dueno del turno (la tabla pago lo exige)
 * @param nombreComercio nombre del comercio
 * @param nombreServicio nombre del servicio a cobrar
 * @param nombreBarbero nombre del barbero que atenderá
 */
public record DatosCobro(BigDecimal monto, String emailCliente, Long comercioId, String nombreComercio, String nombreServicio, String nombreBarbero) {
}
