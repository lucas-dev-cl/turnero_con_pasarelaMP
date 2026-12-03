package com.lucasdev.turnero.domain.comercio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Tokens de la cuenta de Mercado Pago de un comercio (guardados cifrados). */
@Entity
@Table(name = "comercio_mercado_pago")
public class ComercioMercadoPago {

    @Id
    @Column(name = "comercio_id")
    private Long comercioId;

    @Column(name = "mp_user_id", nullable = false)
    private Long mpUserId;

    @Column(name = "access_token", nullable = false, columnDefinition = "text")
    private String accessToken;

    @Column(name = "refresh_token", nullable = false, columnDefinition = "text")
    private String refreshToken;

    @Column(name = "vence_en", nullable = false)
    private Instant venceEn;

    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    /** Constructor exigido por JPA. */
    protected ComercioMercadoPago() {
    }

    /** Crea el registro vacío de un comercio; se completa con actualizar(). */
    public ComercioMercadoPago(Long comercioId) {
        this.comercioId = comercioId;
    }

    /**
     * Reemplaza los dos tokens juntos.
     *
     * @param mpUserId     id de la cuenta de Mercado Pago
     * @param accessToken  access token cifrado
     * @param refreshToken refresh token cifrado
     * @param venceEn      vencimiento del access token
     */
    public void actualizar(Long mpUserId, String accessToken, String refreshToken, Instant venceEn) {
        this.mpUserId = mpUserId;
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.venceEn = venceEn;
        this.actualizadoEn = Instant.now();
    }

    public Long getComercioId() { return comercioId; }
    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public Instant getVenceEn() { return venceEn; }
    public Long getMpUserId() {return mpUserId; }
}
