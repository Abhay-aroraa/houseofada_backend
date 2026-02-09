package com.example.houseofada.service;

import com.example.houseofada.exception.UserNotFoundException;
import com.example.houseofada.model.ForgotPasswordOtp;
import com.example.houseofada.model.User;
import com.example.houseofada.repository.ForgotPasswordOtpRepository;
import com.example.houseofada.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class ForgotPasswordService {

    private final UserRepository userRepository;
    private final ForgotPasswordOtpRepository otpRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    // --------------------------------------------------
    // STEP 1: Send OTP
    // --------------------------------------------------

    @Transactional
    public void sendForgotOtp(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found with email: " + email));

        String otp = String.valueOf(100000 + new Random().nextInt(900000));

        // ✅ find existing OTP or create new
        ForgotPasswordOtp entity =
                otpRepository.findByEmail(email)
                        .orElse(new ForgotPasswordOtp());

        entity.setEmail(email);
        entity.setOtp(otp);
        entity.setExpiresAt(LocalDateTime.now().plusMinutes(5));

        otpRepository.save(entity);

        // async email sending
        emailService.sendForgotPasswordOtp(email, otp, null);

        log.info("Forgot password OTP sent to {}", email);
    }


    // --------------------------------------------------
    // STEP 2: Verify OTP
    // --------------------------------------------------
    public boolean verifyForgotOtp(String email, String otp) {

        ForgotPasswordOtp savedOtp = otpRepository.findByEmail(email)
                .orElse(null);

        if (savedOtp == null) {
            return false;
        }

        if (savedOtp.getExpiresAt().isBefore(LocalDateTime.now())) {
            otpRepository.deleteByEmail(email);
            return false;
        }

        if (!savedOtp.getOtp().equals(otp)) {
            return false;
        }

        // OTP verified → delete it
        otpRepository.deleteByEmail(email);
        return true;
    }

    // --------------------------------------------------
    // STEP 3: Reset Password
    // --------------------------------------------------
    public void resetPassword(String email, String newPassword) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found with email: " + email));

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        log.info("Password reset successful for {}", email);
    }
}
