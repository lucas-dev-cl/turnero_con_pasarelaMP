package com.lucasdev.turnero.service.mp;

import com.lucasdev.turnero.domain.pagoMp.EstadoPago;
import com.lucasdev.turnero.domain.pagoMp.Pago;
import com.lucasdev.turnero.dto.pago.OrderCreada;

/** Contrato de una pasarela de pago. Cambiar de proveedor es implementar esto. */
public interface PasarelaPago {

    /**
     * Crea la order de cobro.
     *
     * @param pago         pago pendiente ya guardado
     * @param emailCliente email del que paga
     * @param nombreComercio nombre del comercio
     * @param nombreServicio nombre del servicio a cobrar
     * @param nombreBarbero nombre del barbero que atenderá
     * @return id y URL de la order
     */
    OrderCreada crearOrder(Pago pago, String emailCliente, String nombreComercio, String nombreServicio, String nombreBarbero);

    /**
     * Consulta el estado real de una order.
     *
     * @param turnoId turno de la order, define qué token usar
     * @param orderId id de la order
     * @return estado traducido a nuestro dominio
     */
    EstadoPago consultarEstado(Long turnoId, String orderId);
}
