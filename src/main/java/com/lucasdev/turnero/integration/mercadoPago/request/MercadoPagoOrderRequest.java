package com.lucasdev.turnero.integration.mercadoPago.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Cuerpo de {@code POST /v1/orders}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MercadoPagoOrderRequest(
        String type,
        @JsonProperty("processing_mode") String processingMode,
        @JsonProperty("total_amount") String totalAmount,
        @JsonProperty("external_reference") String externalReference,
        Payer payer,
        Config config,
        List<Item> items) {

    /** Datos del que paga. Opcional: si se manda, el email es obligatorio. */
    public record Payer(String email) {
    }

    /** Configuración de la order. */
    public record Config(Online online) {
    }

    /** Comportamiento del checkout online: a dónde vuelve el cliente después de pagar. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Online(
            @JsonProperty("success_url") String successUrl,
            @JsonProperty("failure_url") String failureUrl,
            @JsonProperty("pending_url") String pendingUrl,
            @JsonProperty("auto_return") String autoReturn) {
    }

    /** Lo que se cobra. Para un turno, un solo ítem con cantidad 1. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            String title,
            String description,
            int quantity,
            @JsonProperty("unit_price") String unitPrice) {
    }
}
