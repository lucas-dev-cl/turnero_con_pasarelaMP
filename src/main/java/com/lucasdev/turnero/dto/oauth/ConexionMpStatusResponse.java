package com.lucasdev.turnero.dto.oauth;

import java.time.Instant;

public record ConexionMpStatusResponse(
        boolean conectado,
        Long mpUserId,
        Instant venceEn,
        boolean tokenVigente
) {
    public static ConexionMpStatusResponse noConectado() {
        return new ConexionMpStatusResponse(false, null, null, false);
    }

    public static ConexionMpStatusResponse conectado(Long mpUserId, Instant venceEn, boolean tokenVigente) {
        return new ConexionMpStatusResponse(true, mpUserId, venceEn, tokenVigente);
    }
}
