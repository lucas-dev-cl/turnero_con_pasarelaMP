package com.lucasdev.turnero.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Convierte los errores de pago en respuestas HTTP claras. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PagoExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(PagoExceptionHandler.class);

    /** 409: el pago no corresponde. */
    @ExceptionHandler(PagoNoPermitidoException.class)
    public ProblemDetail noPermitido(PagoNoPermitidoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    /** 502: falló la pasarela. El detalle técnico solo va al log. */
    @ExceptionHandler(PasarelaPagoException.class)
    public ProblemDetail pasarela(PasarelaPagoException e) {
        log.error("Error con la pasarela de pago", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "No se pudo procesar el pago. Probá de nuevo en unos minutos.");
    }
}
