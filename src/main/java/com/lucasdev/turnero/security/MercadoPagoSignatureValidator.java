package com.lucasdev.turnero.security;

import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

/** Verifica que un webhook venga realmente de Mercado Pago. */
@Component
public class MercadoPagoSignatureValidator {

    private final String secret;

    public MercadoPagoSignatureValidator(MercadoPagoProperties props) {
        this.secret = props.webhookSecret();
    }

    /**
     * Recalcula el HMAC-SHA256 y lo compara con el del header.
     *
     * @param xSignature header {@code x-signature}, formato {@code ts=...,v1=...}
     * @param xRequestId header {@code x-request-id}
     * @param dataId     query param {@code data.id}
     * @return true si la firma es válida
     */
    public boolean esValida(String xSignature, String xRequestId, String dataId) {
        if (xSignature == null) {
            return false;
        }
        String ts = null;
        String v1 = null;
        for (String parte : xSignature.split(",")) {
            String[] claveValor = parte.split("=", 2);
            if (claveValor.length != 2) {
                continue;
            }
            switch (claveValor[0].trim()) {
                case "ts" -> ts = claveValor[1].trim();
                case "v1" -> v1 = claveValor[1].trim();
                default -> { }
            }
        }
        if (ts == null || v1 == null) {
            return false;
        }

        // Si falta un valor, Mercado Pago omite ese par del texto firmado.
        StringBuilder manifest = new StringBuilder();
        if (dataId != null) {
            manifest.append("id:").append(dataId.toLowerCase(Locale.ROOT)).append(';');
        }
        if (xRequestId != null) {
            manifest.append("request-id:").append(xRequestId).append(';');
        }
        manifest.append("ts:").append(ts).append(';');

        // Comparación en tiempo constante.
        return MessageDigest.isEqual(
                hmac(manifest.toString()).getBytes(StandardCharsets.UTF_8),
                v1.getBytes(StandardCharsets.UTF_8));
    }

    /** HMAC-SHA256 en hexadecimal usando la clave secreta. */
    private String hmac(String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo calcular la firma", e);
        }
    }
}
