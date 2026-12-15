package com.example.houseofada.controller;



import com.example.houseofada.service.RedisTestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RedisTestController {

    private final RedisTestService redisTestService;

    public RedisTestController(RedisTestService redisTestService) {
        this.redisTestService = redisTestService;
    }

    @GetMapping("/api/test/redis")
    public String testRedis() {
        return redisTestService.testConnection();
    }
}
