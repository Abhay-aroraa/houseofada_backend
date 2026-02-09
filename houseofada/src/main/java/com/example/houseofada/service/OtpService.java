package com.example.houseofada.service;

import com.example.houseofada.model.OtpVerification;
import com.example.houseofada.model.User;
import com.example.houseofada.repository.OtpVerificationRepository;
import com.example.houseofada.security.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Slf4j
@Service
public class OtpService {

    private final OtpVerificationRepository otpRepository;
    private final JwtUtil jwtUtil;

    public OtpService(OtpVerificationRepository otpRepository,
                      JwtUtil jwtUtil) {
        this.otpRepository = otpRepository;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public String generateOtp(String email) {

        String otp = String.valueOf(100000 + new Random().nextInt(900000));

        OtpVerification entity =
                otpRepository.findByEmail(email)
                        .orElse(new OtpVerification());

        entity.setEmail(email);
        entity.setOtp(otp);
        entity.setExpiresAt(LocalDateTime.now().plusMinutes(5));

        otpRepository.save(entity);

        log.info("OTP generated for {}", email);

        return otp;
    }

    public boolean isOtpValid(String email, String otp) {

        return otpRepository.findByEmail(email)
                .filter(e -> e.getExpiresAt().isAfter(LocalDateTime.now()))
                .filter(e -> e.getOtp().equals(otp))
                .map(e -> {
                    otpRepository.deleteByEmail(email);
                    log.info("OTP verified successfully for {}", email);
                    return true;
                })
                .orElse(false);
    }

    public String generateTokenForUser(User user) {
        return jwtUtil.generateToken(user.getEmail(), user.getRole());
    }
}

