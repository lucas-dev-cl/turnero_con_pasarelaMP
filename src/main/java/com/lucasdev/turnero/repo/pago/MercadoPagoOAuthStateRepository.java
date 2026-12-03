package com.lucasdev.turnero.repo.pago;

import com.lucasdev.turnero.domain.pagoMp.MercadoPagoOAuthState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/** Repositorio para la tabla {@code mp_oauth_state}. */
public interface MercadoPagoOAuthStateRepository extends JpaRepository<MercadoPagoOAuthState, String> {

    /**
     * Borra los estados que ya vencieron.
     *
     * <p>Es un {@code delete}, así que necesita transacción. La abrimos acá (y no en el
     * servicio) para que funcione desde cualquier llamador, incluido el arranque del OAuth,
     * que no es transaccional.</p>
     */
    @Modifying
    @Transactional
    @Query("delete from MercadoPagoOAuthState s where s.venceEn < :ahora")
    void borrarVencidos(@Param("ahora") Instant ahora);

    /** Marca un state como consumido (borrándolo). Devuelve cuántas filas borró. */
    @Modifying
    @Transactional
    @Query("delete from MercadoPagoOAuthState s where s.state = :state")
    int consumir(@Param("state") String state);
}
