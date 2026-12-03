package com.lucasdev.turnero.integration.mercadoPago.request;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Cuerpo de {@code POST /v1/orders}. */
public record MercadoPagoOrderRequest(
        String type,
        @JsonProperty("processing_mode") String processingMode,
        @JsonProperty("total_amount") String totalAmount,
        @JsonProperty("external_reference") String externalReference,
        Payer payer,
        Config config) {

    /** Datos del que paga. */
    public record Payer(String email) {
    }

    /** Configuración de la order. */
    public record Config(Online online) {
    }

    /** URLs a las que vuelve el cliente. */
    public record Online(
            @JsonProperty("success_url") String successUrl,
            @JsonProperty("failure_url") String failureUrl,
            @JsonProperty("pending_url") String pendingUrl) {
    }
}
