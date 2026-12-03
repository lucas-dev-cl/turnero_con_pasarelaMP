package com.lucasdev.turnero.domain.pagoMp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Valor aleatorio que relaciona un pedido de conexión con su comercio. */
@Entity
@Table(name = "mp_oauth_state")
public class MercadoPagoOAuthState {

    @Id
    @Column(length = 64)
    private String state;

    @Column(name = "comercio_id", nullable = false)
    private Long comercioId;

    @Column(name = "vence_en", nullable = false)
    private Instant venceEn;

    /** Constructor exigido por JPA. */
    protected MercadoPagoOAuthState() {
    }

    public MercadoPagoOAuthState(String state, Long comercioId, Instant venceEn) {
        this.state = state;
        this.comercioId = comercioId;
        this.venceEn = venceEn;
    }

    public Long getComercioId() { return comercioId; }
    public Instant getVenceEn() { return venceEn; }
}
