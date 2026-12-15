package com.example.houseofada.service;

import com.example.houseofada.model.User;
import com.example.houseofada.security.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
public class OtpService {

    private final StringRedisTemplate redisTemplate;
    private final JwtUtil jwtUtil;

    private final SecureRandom random = new SecureRandom();

    private static final String OTP_PREFIX =
            "houseofada:otp:verification:";

    private static final Duration OTP_TTL =
            Duration.ofMinutes(5);

    @Value("${OTP_SECRET}")
    private String otpSecret;

    public OtpService(
            StringRedisTemplate redisTemplate,
            JwtUtil jwtUtil
    ) {
        this.redisTemplate = redisTemplate;
        this.jwtUtil = jwtUtil;
    }

    public String generateOtp(String email) {

        String key = getKey(email);

        String otp = String.valueOf(
                100000 + random.nextInt(900000)
        );

        String hashedOtp = hashOtp(key, otp);

        redisTemplate.opsForValue().set(
                key,
                hashedOtp + ":0",
                OTP_TTL
        );

        log.info("Verification OTP generated");

        return otp;
    }

    public boolean isOtpValid(String email, String otp) {

        if (otp == null || !otp.trim().matches("[0-9]{6}")) {
            return false;
        }

        String key = getKey(email);

        String hashedOtp = hashOtp(key, otp.trim());

        Long result = redisTemplate.execute(
                VERIFY_SCRIPT,
                List.of(key),
                hashedOtp
        );

        return Long.valueOf(1L).equals(result);
    }

    private String getKey(String email) {

        return OTP_PREFIX +
                email.trim().toLowerCase(Locale.ROOT);
    }

    private String hashOtp(String key, String otp) {

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                    otpSecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));

            byte[] hash = mac.doFinal(
                    (key + ":" + otp)
                            .getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "OTP hashing failed", e
            );
        }
    }

    public String generateTokenForUser(User user) {

        return jwtUtil.generateToken(
                user.getEmail(),
                user.getRole()
        );
    }

    private static final DefaultRedisScript<Long> VERIFY_SCRIPT =
            new DefaultRedisScript<>("""
                local value = redis.call('GET', KEYS[1])

                if not value then
                    return 0
                end

                local hash, attempts =
                    string.match(value, '^([^:]+):(%d+)$')

                if not hash then
                    return 0
                end

                if hash == ARGV[1] then
                    redis.call('DEL', KEYS[1])
                    return 1
                end

                attempts = tonumber(attempts) + 1

                if attempts >= 5 then
                    redis.call('DEL', KEYS[1])
                    return 0
                end

                redis.call(
                    'SET',
                    KEYS[1],
                    hash .. ':' .. attempts,
                    'KEEPTTL'
                )

                return 0
                """, Long.class);
}