package com.lucasdev.turnero.integration.mercadoPago.webClient;

import com.lucasdev.turnero.error.PasarelaPagoException;
import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoProperties;
import com.lucasdev.turnero.service.mp.TokenOAuthComercio;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Decide con qué access token se llama a Mercado Pago. */
@Component
public class MercadoPagoTokenProvider {

    private final MercadoPagoProperties props;
    private final ObjectProvider<TokenOAuthComercio> oauth;

    public MercadoPagoTokenProvider(MercadoPagoProperties props,
                                    ObjectProvider<TokenOAuthComercio> oauth) {
        this.props = props;
        this.oauth = oauth;
    }

    /**
     * Elige el origen del token según la bandera.
     *
     * @param turnoId         turno involucrado
     * @param usarTokenLocal  true: variable de entorno; false: OAuth
     * @return access token a usar
     */
    public String obtenerToken(Long turnoId, boolean usarTokenLocal) {
        return usarTokenLocal ? tokenDeEntorno() : tokenDeOAuth(turnoId);
    }

    /** Token único de application.properties: pruebas o un solo dueño. */
    private String tokenDeEntorno() {
        String token = props.accessToken();
        if (token == null || token.isBlank()) {
            throw new PasarelaPagoException("Falta configurar mp.access-token", null);
        }
        return token;
    }

    /** Token propio de cada comercio, obtenido por OAuth. */
    private String tokenDeOAuth(Long turnoId) {
        TokenOAuthComercio fuente = oauth.getIfAvailable();
        if (fuente == null) {
            throw new PasarelaPagoException("OAuth todavía no está implementado", null);
        }
        return fuente.accessTokenDelTurno(turnoId);
    }
}
