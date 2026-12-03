package com.lucasdev.turnero.repo.comercio;

import com.lucasdev.turnero.domain.comercio.ComercioMercadoPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Repositorio para la tabla {@code comercio_mercado_pago}. */
public interface ComercioMercadoPagoRepository extends JpaRepository<ComercioMercadoPago, Long> {

    /** Busca la configuración OAuth de un comercio. */
    Optional<ComercioMercadoPago> findByComercioId(Long comercioId);
}
