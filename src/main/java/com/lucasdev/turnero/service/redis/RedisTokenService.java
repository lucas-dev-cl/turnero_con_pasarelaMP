package com.lucasdev.turnero.service.redis;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RedisTokenService {

    private static final String MP_REFRESH_CACHE = "mp_refresh_tokens";
    private static final String USER_REFRESH_CACHE = "user_refresh_tokens";

    /**
     * Guarda el refresh token de Mercado Pago para un comercio.
     * TTL: 6 meses (tiempo típico de refresh token de MP)
     */
    @CachePut(value = MP_REFRESH_CACHE, key = "#comercioId")
    public String saveMpRefreshToken(Long comercioId, String refreshToken) {
        return refreshToken;
    }

    /**
     * Obtiene el refresh token de Mercado Pago para un comercio.
     */
    @Cacheable(value = MP_REFRESH_CACHE, key = "#comercioId")
    public String getMpRefreshToken(Long comercioId) {
        return null;
    }

    /**
     * Elimina el refresh token de Mercado Pago para un comercio.
     */
    @CacheEvict(value = MP_REFRESH_CACHE, key = "#comercioId")
    public void evictMpRefreshToken(Long comercioId) {
    }

    /**
     * Guarda el refresh token de un usuario de la aplicación.
     * TTL: 7 días
     */
    @CachePut(value = USER_REFRESH_CACHE, key = "#userId")
    public String saveUserRefreshToken(Long userId, String refreshToken) {
        return refreshToken;
    }

    /**
     * Obtiene el refresh token de un usuario de la aplicación.
     */
    @Cacheable(value = USER_REFRESH_CACHE, key = "#userId")
    public String getUserRefreshToken(Long userId) {
        return null;
    }

    /**
     * Elimina el refresh token de un usuario (logout).
     */
    @CacheEvict(value = USER_REFRESH_CACHE, key = "#userId")
    public void evictUserRefreshToken(Long userId) {
    }
}
