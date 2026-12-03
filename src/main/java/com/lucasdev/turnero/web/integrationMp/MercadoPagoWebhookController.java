package com.lucasdev.turnero.web.integrationMp;

import com.lucasdev.turnero.security.MercadoPagoSignatureValidator;
import com.lucasdev.turnero.service.mp.PagoNotificacionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Recibe los avisos de Mercado Pago. Es público: se protege con la firma. */
@RestController
@Slf4j
public class MercadoPagoWebhookController {

    private final MercadoPagoSignatureValidator validator;
    private final PagoNotificacionService notificaciones;

    public MercadoPagoWebhookController(MercadoPagoSignatureValidator validator,
                                        PagoNotificacionService notificaciones) {
        this.validator = validator;
        this.notificaciones = notificaciones;
    }

    /**
     * Responde 200 si se procesó el pago del cliente, 401 si la firma es inválida. Si falla el
     * procesamiento responde con error y Mercado Pago reintenta.
     */
    @PostMapping("/api/webhooks/mercadopago")
    public ResponseEntity<Void> recibir(
            @RequestHeader(name = "x-signature", required = false) String signature,
            @RequestHeader(name = "x-request-id", required = false) String requestId,
            @RequestParam(name = "data.id", required = false) String dataId,
            @RequestParam(name = "type", required = false) String type) {

        if (!validator.esValida(signature, requestId, dataId)) {
            log.warn("Webhook rechazado. type={}, dataId={}, requestId={}, signature={}",
                    type, dataId, requestId, signature);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if ("order".equals(type) && dataId != null) {
            notificaciones.procesar(dataId);
        }
        return ResponseEntity.ok().build();
    }
}
