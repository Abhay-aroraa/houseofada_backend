package com.example.houseofada.controller;

import com.example.houseofada.service.ForgotPasswordService;
import com.example.houseofada.service.RateLimitService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Slf4j
public class ForgotPasswordController {

    private final ForgotPasswordService forgotPasswordService;
    private final RateLimitService rateLimitService;

    // ==========================================
    // STEP 1: SEND OTP
    // ==========================================

    @PostMapping("/forgot-password")
    public ResponseEntity<?> sendOtp(
            @RequestParam String email
    ) {

        email = email.trim()
                .toLowerCase(Locale.ROOT);

        if (email.length() > 254 ||
                !email.matches(
                        "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
                )) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error", "Invalid email address"
                    ));
        }

        try {

            if (!rateLimitService
                    .allowForgotOtpRequest(email)) {

                long remaining = Math.max(
                        rateLimitService
                                .getForgotRemainingCooldown(email),
                        1
                );

                return ResponseEntity.status(429)
                        .header(
                                "Retry-After",
                                String.valueOf(remaining)
                        )
                        .body(Map.of(
                                "error",
                                "Please wait before requesting another OTP",
                                "retryAfter",
                                remaining
                        ));
            }

            boolean sent = forgotPasswordService
                    .sendForgotOtp(email);

            if (!sent) {
                log.warn("Password reset email was not accepted");
            }

            long remaining = rateLimitService
                    .getForgotRemainingCooldown(email);

            // Generic response to reduce account enumeration.
            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "If an account exists, an OTP will be sent",
                            "retryAfter",
                            remaining,
                            "expiresIn",
                            300
                    )
            );

        } catch (DataAccessException e) {

            return ResponseEntity.status(503)
                    .body(Map.of(
                            "error",
                            "Service temporarily unavailable"
                    ));

        } catch (Exception e) {

            log.error("Forgot password request failed", e);

            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "error", "Failed to process request"
                    ));
        }
    }

    // ==========================================
    // STEP 2: VERIFY OTP
    // ==========================================

    @PostMapping("/verify-forgot-otp")
    public ResponseEntity<?> verifyOtp(
            @RequestParam String email,
            @RequestParam String otp
    ) {

        try {

            String resetToken = forgotPasswordService
                    .verifyForgotOtp(email, otp);

            if (resetToken == null) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "error", "Invalid or expired OTP"
                        ));
            }

            return ResponseEntity.ok()
                    .header("Cache-Control", "no-store")
                    .body(Map.of(
                            "message", "OTP verified",
                            "resetToken", resetToken,
                            "expiresIn", 300
                    ));

        } catch (DataAccessException e) {

            return ResponseEntity.status(503)
                    .body(Map.of(
                            "error",
                            "Service temporarily unavailable"
                    ));
        }
    }

    // ==========================================
    // STEP 3: RESET PASSWORD
    // ==========================================

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(
            @RequestBody Map<String, String> request
    ) {

        String email = request.get("email");
        String newPassword = request.get("newPassword");
        String resetToken = request.get("resetToken");

        if (email == null || email.isBlank() ||
                newPassword == null ||
                resetToken == null) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error", "Required fields are missing"
                    ));
        }

        try {

            boolean reset = forgotPasswordService.resetPassword(
                    email,
                    newPassword,
                    resetToken
            );

            if (!reset) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "error",
                                "Invalid or expired reset session"
                        ));
            }

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Password reset successful"
                    )
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error", e.getMessage()
                    ));

        } catch (DataAccessException e) {

            log.error("Password reset failed", e);

            return ResponseEntity.status(503)
                    .body(Map.of(
                            "error",
                            "Reset failed. Please request a new OTP."
                    ));
        }
    }
}