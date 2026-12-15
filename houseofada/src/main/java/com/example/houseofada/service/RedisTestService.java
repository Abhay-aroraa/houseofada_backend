package com.example.houseofada.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class RedisTestService {

    private final StringRedisTemplate redisTemplate;

    public RedisTestService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String testConnection() {

        redisTemplate.opsForValue().set(
                "houseofada:test",
                "Hello Redis!",
                24,
                TimeUnit.HOURS
        );

        return redisTemplate.opsForValue()
                .get("houseofada:test");
    }
}
