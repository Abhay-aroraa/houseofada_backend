
package com.example.houseofada.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final StringRedisTemplate redisTemplate;

    private static final String OTP_COOLDOWN_PREFIX =
            "houseofada:rate:otp:cooldown:";

    private static final String OTP_WINDOW_PREFIX =
            "houseofada:rate:otp:window:";

    private static final String FORGOT_COOLDOWN_PREFIX =
            "houseofada:rate:forgot:cooldown:";

    private static final String FORGOT_WINDOW_PREFIX =
            "houseofada:rate:forgot:window:";

    private static final long COOLDOWN_SECONDS = 60;
    private static final long WINDOW_SECONDS = 600;
    private static final int MAX_REQUESTS = 3;

    private static final DefaultRedisScript<Long> RATE_LIMIT_SCRIPT =
            new DefaultRedisScript<>("""
                    
                    local cooldown = redis.call('EXISTS', KEYS[1])
                    
                    if cooldown == 1 then
                        return 0
                    end
                    
                    local count = tonumber(
                        redis.call('GET', KEYS[2]) or '0'
                    )
                    
                    if count >= tonumber(ARGV[1]) then
                        return 0
                    end
                    
                    local newCount = redis.call('INCR', KEYS[2])
                    
                    if newCount == 1 then
                        redis.call('EXPIRE', KEYS[2], ARGV[2])
                    end
                    
                    redis.call(
                        'SET',
                        KEYS[1],
                        '1',
                        'EX',
                        ARGV[3]
                    )
                    
                    return 1
                    
                    """, Long.class);

    // Registration OTP rate limiting

    public boolean allowOtpRequest(String email) {

        String normalizedEmail = normalizeEmail(email);

        return allowRequest(
                OTP_COOLDOWN_PREFIX + normalizedEmail,
                OTP_WINDOW_PREFIX + normalizedEmail
        );
    }

    public long getRemainingCooldown(String email) {

        String normalizedEmail = normalizeEmail(email);

        return getRetryAfter(
                OTP_COOLDOWN_PREFIX + normalizedEmail,
                OTP_WINDOW_PREFIX + normalizedEmail
        );
    }

    // Forgot password OTP rate limiting

    public boolean allowForgotOtpRequest(String email) {

        String normalizedEmail = normalizeEmail(email);

        return allowRequest(
                FORGOT_COOLDOWN_PREFIX + normalizedEmail,
                FORGOT_WINDOW_PREFIX + normalizedEmail
        );
    }

    public long getForgotRemainingCooldown(String email) {

        String normalizedEmail = normalizeEmail(email);

        return getRetryAfter(
                FORGOT_COOLDOWN_PREFIX + normalizedEmail,
                FORGOT_WINDOW_PREFIX + normalizedEmail
        );
    }

    // Common rate limiting logic

    private boolean allowRequest(
            String cooldownKey,
            String windowKey
    ) {

        Long result = redisTemplate.execute(
                RATE_LIMIT_SCRIPT,
                List.of(cooldownKey, windowKey),
                String.valueOf(MAX_REQUESTS),
                String.valueOf(WINDOW_SECONDS),
                String.valueOf(COOLDOWN_SECONDS)
        );

        return Long.valueOf(1L).equals(result);
    }

    // Calculate when the next request is allowed

    private long getRetryAfter(
            String cooldownKey,
            String windowKey
    ) {

        Long cooldownTtl =
                redisTemplate.getExpire(cooldownKey);

        long remainingCooldown = cooldownTtl == null
                ? 0
                : Math.max(cooldownTtl, 0);

        String countValue =
                redisTemplate.opsForValue().get(windowKey);

        if (countValue != null
                && Long.parseLong(countValue) >= MAX_REQUESTS) {

            Long windowTtl =
                    redisTemplate.getExpire(windowKey);

            long remainingWindow = windowTtl == null
                    ? 0
                    : Math.max(windowTtl, 0);

            return Math.max(
                    remainingCooldown,
                    remainingWindow
            );
        }

        return remainingCooldown;
    }

    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }
}
