package com.lucasdev.turnero.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableCaching
public class RedisCacheConfig {

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {

        // Validador de tipos: define qué clases se pueden deserializar desde Redis.
        // Evita que un JSON manipulado instancie clases arbitrarias (vulnerabilidad de deserialización).
        var ptv = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("com.lucasdev.turnero.") // tus clases (DTOs, entidades cacheadas)
                .allowIfSubType("java.util.")            // colecciones: List, Map, Set
                .allowIfSubType("java.time.")            // fechas: LocalDateTime, Instant, etc.
                .build();

        // Serializer JSON con Jackson 3 (reemplazo de GenericJackson2JsonRedisSerializer).
        // El default typing guarda el tipo de clase dentro del JSON, así al leer de Redis
        // te devuelve tu objeto real y no un LinkedHashMap.
        var valueSerializer = GenericJacksonJsonRedisSerializer.builder()
                .enableDefaultTyping(ptv)
                .build();

        // Configuración base que heredan todas las cachés
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofHours(1))   // vencimiento por defecto: 1 hora
                .disableCachingNullValues()      // no guarda nulls en Redis
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))  // claves como texto plano (legibles en redis-cli)
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(valueSerializer));             // valores como JSON con info de tipo

        // Configuraciones específicas por caché.
        // entryTtl() devuelve una copia de defaultConfig con otro TTL; el resto (serializers, nulls) se mantiene.
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();

        // Refresh tokens de Mercado Pago: 180 días
        cacheConfigurations.put("mp_refresh_tokens", defaultConfig.entryTtl(Duration.ofDays(180)));

        // Refresh tokens de usuarios: 7 días
        cacheConfigurations.put("user_refresh_tokens", defaultConfig.entryTtl(Duration.ofDays(7)));

        // Arma el CacheManager: usa defaultConfig para cualquier caché no listada
        // y las configs específicas para las del mapa
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigurations)
                .build();
    }
}
