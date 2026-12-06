package com.lucasdev.turnero.integration.mercadoPago.webClient;

import com.lucasdev.turnero.domain.pagoMp.EstadoPago;
import com.lucasdev.turnero.domain.pagoMp.Pago;
import com.lucasdev.turnero.dto.pago.OrderCreada;
import com.lucasdev.turnero.error.PasarelaPagoException;
import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoOrderRequest;
import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoOrderResponse;
import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoProperties;
import com.lucasdev.turnero.service.mp.PasarelaPago;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;
import reactor.core.publisher.Mono;

import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;

/** Implementación de {@link PasarelaPago} con la API de Orders de Mercado Pago. es la que le habla a MP para cobrar. Tiene dos operaciones: crearOrder y consultarEstado*/
@Component
public class MercadoPagoPasarela implements PasarelaPago {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final WebClient web;
    private final MercadoPagoProperties props;

    private final MercadoPagoTokenProvider tokens;

    public MercadoPagoPasarela(WebClient mercadoPagoWebClient, MercadoPagoProperties props,
                               MercadoPagoTokenProvider tokens) {
        this.web = mercadoPagoWebClient;
        this.props = props;
        this.tokens = tokens;
    }

    /**
     * crea la orden de pago y te devuelve el ID y la URL de checkout, donde el cliente paga.
     *
     * @param pago         pago pendiente ya guardado
     * @param emailCliente email del que paga
     * @param nombreComercio nombre del comercio
     * @param nombreServicio nombre del servicio a cobrar
     * @param nombreBarbero nombre del barbero que atenderá
     * @return
     */
    @Override
    public OrderCreada crearOrder(Pago pago, String emailCliente, String nombreComercio, String nombreServicio, String nombreBarbero) {
        String montoStr = pago.getMonto().setScale(2, RoundingMode.HALF_UP).toPlainString();

        var item = new MercadoPagoOrderRequest.Item(
                nombreComercio,
                String.format("%s con %s", nombreServicio, nombreBarbero),
                1,
                montoStr
        );

        MercadoPagoOrderRequest body = new MercadoPagoOrderRequest(
                "online",
                "manual",
                montoStr,
                "turno_" + pago.getTurnoId(),
                new MercadoPagoOrderRequest.Payer(emailCliente),
                new MercadoPagoOrderRequest.Config(
                        new MercadoPagoOrderRequest.Online(
                                props.successUrl(), props.failureUrl(), props.pendingUrl(), "approved")
                ),
                List.of(item)
        );

        String token = tokens.obtenerToken(pago.getTurnoId(), props.usarTokenLocal());

        MercadoPagoOrderResponse order = ejecutar(web.post()
                .uri("/v1/orders")
                .headers(h -> h.setBearerAuth(token))
                .header("X-Idempotency-Key", pago.getIdempotencyKey().toString())
                .bodyValue(body)
                .retrieve()
                .bodyToMono(MercadoPagoOrderResponse.class));

        return new OrderCreada(order.id(), order.checkoutUrl());
    }

    /**
     * le pregunta a MP cómo va una orden y traduce el estado de MP a tu EstadoPago.
     *
     * @param turnoId turno de la order, define qué token usar
     * @param orderId id de la order
     * @return
     */
    @Override
    public EstadoPago consultarEstado(Long turnoId, String orderId) {
        String token = tokens.obtenerToken(turnoId, props.usarTokenLocal());

        MercadoPagoOrderResponse order = ejecutar(web.get()
                .uri("/v1/orders/{id}", orderId)
                .headers(h -> h.setBearerAuth(token))
                .retrieve()
                .bodyToMono(MercadoPagoOrderResponse.class));

        return traducir(order.status(), order.statusDetail());
    }

    /** Ejecuta el llamado y convierte cualquier falla en una excepción propia. */
    private MercadoPagoOrderResponse ejecutar(Mono<MercadoPagoOrderResponse> llamada) {
        try {
            MercadoPagoOrderResponse respuesta = llamada.block(TIMEOUT);
            if (respuesta == null) {
                throw new PasarelaPagoException("Mercado Pago respondió vacío", null);
            }
            return respuesta;
        } catch (WebClientException e) {
            // Intenta obtener el body del error
            String errorBody = e.getMessage();
            String mensaje = "No se pudo comunicar con Mercado Pago";
            if (errorBody != null && !errorBody.isEmpty()) {
                mensaje += ": " + errorBody;
            } else {
                mensaje += " - " + e.getMessage();
            }
            throw new PasarelaPagoException(mensaje, e);
        } catch (IllegalStateException e) {
            // IllegalStateException es lo que lanza block() al vencer el tiempo.
            throw new PasarelaPagoException("Timeout al comunicar con Mercado Pago (10s)", e);
        }
    }

    /** Traduce status y status_detail de la order a nuestro {@link EstadoPago}. */
    private EstadoPago traducir(String status, String detalle) {
        if ("refunded".equals(status) || "refunded".equals(detalle)) {
            return EstadoPago.REEMBOLSADO;
        }
        return switch (status) {
            case "processed" -> "accredited".equals(detalle) || "partially_refunded".equals(detalle)
                    ? EstadoPago.APROBADO
                    : EstadoPago.PENDIENTE;
            case "failed" -> EstadoPago.RECHAZADO;
            case "canceled" -> EstadoPago.CANCELADO;
            default -> EstadoPago.PENDIENTE;
        };
    }
}
