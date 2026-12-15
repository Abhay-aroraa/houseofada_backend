package com.example.houseofada.config;

import com.example.houseofada.dto.ProductResponse;
import com.example.houseofada.dto.ProductPageResponse;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.data.redis.cache.BatchStrategies;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Configuration
@EnableCaching
public class RedisCacheConfig {

    @Bean
    public RedisCacheManager cacheManager(
            RedisConnectionFactory connectionFactory,
            ObjectMapper objectMapper) {

        RedisCacheConfiguration defaultConfig =
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofHours(24))
                        .disableCachingNullValues()
                        .prefixCacheNameWith("houseofada:v2:");

        // Individual product serializer
        Jackson2JsonRedisSerializer<ProductResponse>
                productSerializer =
                new Jackson2JsonRedisSerializer<>(
                        objectMapper,
                        ProductResponse.class
                );

        // Latest products serializer
        Jackson2JsonRedisSerializer<ProductPageResponse>
                pageSerializer =
                new Jackson2JsonRedisSerializer<>(
                        objectMapper,
                        ProductPageResponse.class
                );

        // Category products list serializer
        JavaType listType = objectMapper.getTypeFactory()
                .constructCollectionType(
                        List.class,
                        ProductResponse.class
                );

        Jackson2JsonRedisSerializer<List<ProductResponse>>
                listSerializer =
                new Jackson2JsonRedisSerializer<>(
                        objectMapper,
                        listType
                );

        // Use SCAN instead of KEYS for cache eviction
        RedisCacheWriter cacheWriter =
                RedisCacheWriter.nonLockingRedisCacheWriter(
                        connectionFactory,
                        BatchStrategies.scan(100)
                );

        return RedisCacheManager.builder(cacheWriter)

                .cacheDefaults(defaultConfig)

                .withInitialCacheConfigurations(Map.of(

                        "productById",
                        defaultConfig.serializeValuesWith(
                                RedisSerializationContext
                                        .SerializationPair
                                        .fromSerializer(productSerializer)
                        ),

                        "latestProducts",
                        defaultConfig.serializeValuesWith(
                                RedisSerializationContext
                                        .SerializationPair
                                        .fromSerializer(pageSerializer)
                        ),

                        "productsByCategory",
                        defaultConfig.serializeValuesWith(
                                RedisSerializationContext
                                        .SerializationPair
                                        .fromSerializer(listSerializer)
                        )
                ))

                .transactionAware()
                .build();
    }
}