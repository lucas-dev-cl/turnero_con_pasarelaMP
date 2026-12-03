package com.lucasdev.turnero.web.integrationMp;

import com.lucasdev.turnero.dto.oauth.ConectarResponse;
import com.lucasdev.turnero.dto.oauth.ConexionMpStatusResponse;
import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoOAuthProperties;
import com.lucasdev.turnero.service.comercio.ComercioAcceso;
import com.lucasdev.turnero.service.mp.MercadoPagoOAuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/** Endpoints para que un dueño conecte su cuenta de Mercado Pago. */
@RestController
public class MercadoPagoOAuthController {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoOAuthController.class);

    private final MercadoPagoOAuthService oauth;
    private final ComercioAcceso comercios;
    private final MercadoPagoOAuthProperties     props;

    public MercadoPagoOAuthController(MercadoPagoOAuthService oauth,
                                      ComercioAcceso comercios,
                                      MercadoPagoOAuthProperties props) {
        this.oauth = oauth;
        this.comercios = comercios;
        this.props = props;
    }

    /** Requiere login. Solo el dueño obtiene la URL para autorizar. */
    @GetMapping("/api/v1/admin/mercadopago/conectar")
    public ConectarResponse conectar(@AuthenticationPrincipal Jwt jwt) {
        return new ConectarResponse(oauth.urlDeConexion(jwt.getClaim("comercioId")));
    }

    /**
     * Verifica el estado de conexión del comercio con Mercado Pago.
     * Requiere login. Devuelve si está conectado, el ID de usuario MP y estado del token.
     */
    @GetMapping("/api/v1/admin/mercadopago/estado")
    public ConexionMpStatusResponse estado(@AuthenticationPrincipal Jwt jwt) {
        return oauth.verificarEstadoConexion(jwt.getClaim("comercioId"));
    }

    /**
     * Público: acá vuelve el navegador desde Mercado Pago. Se protege con el
     * state. Siempre redirige al front con el resultado.
     */
    @GetMapping("/api/mercadopago/oauth/callback")
    public ResponseEntity<Void> callback(
            @RequestParam(name = "code", required = false) String code,
            @RequestParam(name = "state", required = false) String state) {
        String resultado = "error";
        if (code != null && state != null) {
            try {
                oauth.completarConexion(code, state);
                resultado = "conectado";
            } catch (RuntimeException e) {
                log.error("Falló la conexión con Mercado Pago", e);
            }
        }
        URI destino = UriComponentsBuilder.fromUriString(props.frontUrl())
                .queryParam("mercadopago", resultado)
                .build()
                .toUri();
        return ResponseEntity.status(HttpStatus.FOUND).location(destino).build();
    }
}