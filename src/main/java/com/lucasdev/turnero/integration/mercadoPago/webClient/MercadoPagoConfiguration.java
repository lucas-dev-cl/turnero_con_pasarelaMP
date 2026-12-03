package com.lucasdev.turnero.integration.mercadoPago.webClient;

import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoOAuthProperties;
import com.lucasdev.turnero.integration.mercadoPago.request.MercadoPagoProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/** Arma el cliente HTTP de Mercado Pago. */

/**
 * es solo configuración. Crea el WebClient con la URL base de MP (el cliente HTTP que usan las demás)
 * y registra las clases de propiedades
 * (MercadoPagoProperties, MercadoPagoOAuthProperties) para que Spring las lea del application.properties.
 */
@Configuration
@EnableConfigurationProperties({MercadoPagoProperties.class, MercadoPagoOAuthProperties.class})
public class MercadoPagoConfiguration {

    /** WebClient con la URL base. El token se agrega en cada llamado. */
    @Bean
    public WebClient mercadoPagoWebClient(WebClient.Builder builder, MercadoPagoProperties props) {
        return builder
                .baseUrl(props.baseUrl())
                .build();
    }
}
