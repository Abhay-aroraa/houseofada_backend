package com.example.houseofada.controller;
import com.example.houseofada.repository.CartRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;

import java.time.Duration;
import com.example.houseofada.dto.AuthUserResponse;
import com.example.houseofada.exception.UserNotFoundException;
import com.example.houseofada.model.AuthRequest;
import com.example.houseofada.model.Product;
import com.example.houseofada.model.User;
import com.example.houseofada.repository.UserRepository;
import com.example.houseofada.security.JwtUtil;
import com.example.houseofada.service.EmailService;
import com.example.houseofada.service.OtpService;
import com.example.houseofada.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.auth.InvalidCredentialsException;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import com.example.houseofada.service.RateLimitService;
import org.springframework.dao.DataAccessException;
import java.util.Locale;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.data.jpa.domain.AbstractPersistable_.id;

@RestController
@Slf4j
@RequestMapping("/auth")
@CrossOrigin(origins = "*")

public class UserController {

    private final UserService userService;
    private final OtpService otpService;
    private final EmailService emailService;
    private final UserRepository userRepository;
    private final RateLimitService rateLimitService;
    private final PasswordEncoder passwordEncoder;
    private final CartRepository cartRepository;
    private final JwtUtil jwtUtil;

    public UserController(UserService userService, OtpService otpService,
                          EmailService emailService, UserRepository userRepository, RateLimitService rateLimitService, CartRepository cartRepository,
                          PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userService = userService;
        this.otpService = otpService;
        this.emailService = emailService;
        this.userRepository = userRepository;
        this.rateLimitService = rateLimitService;
        this.passwordEncoder = passwordEncoder;
        this.cartRepository = cartRepository;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/csrf")
    public ResponseEntity<Map<String, String>> getCsrfToken(
            HttpServletRequest request
    ) {
        CsrfToken csrfToken = (CsrfToken) request.getAttribute(
                CsrfToken.class.getName()
        );

        if (csrfToken == null) {
            return ResponseEntity.status(500)
                    .body(Map.of("error", "CSRF token unavailable"));
        }

        return ResponseEntity.ok(
                Map.of("token", csrfToken.getToken())
        );
    }


    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody AuthRequest request,
            HttpServletResponse httpResponse
    ) throws InvalidCredentialsException {

        log.info("Received login request for email: {}", request.getEmail());

        Map<String, Object> response = userService.loginUser(request);

        String token = (String) response.get("token");

        ResponseCookie cookie = ResponseCookie.from("access_token", token)
                .httpOnly(true)
                .secure(false) // true in production
                .path("/")
                .maxAge(Duration.ofDays(30))
                .sameSite("Lax")
                .build();

        httpResponse.addHeader("Set-Cookie", cookie.toString());

        response.remove("token");

        return ResponseEntity.ok(response);
    }


    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<User> getAllUsers() {
        log.info("Fetching all users");
        return userService.getAllUsersWithCount().getUsers();
    }

    @DeleteMapping("/id/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?>  deleteUser(@PathVariable Long userId) {
        log.info("Request to delete user with ID: {}", userId);


        userService.deleteUserById(userId);
        log.info("user deleted successfully: {}", userId);
        return ResponseEntity.ok(
                Map.of("message", "User deleted successfully")
        );
    }


    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getCurrentUser(Principal principal) {

        User user = userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));

        AuthUserResponse response = new AuthUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole()
        );

        return ResponseEntity.ok(response);
    }


    @PostMapping("/send-otp")
    public ResponseEntity<?> sendOtp(
            @RequestBody Map<String, String> request
    ) {

        String email = request.get("email");

        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error", "Email is required"
                    ));
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        if (email.length() > 254 ||
                !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error", "Invalid email address"
                    ));
        }

        try {

            // STEP 1: Check Redis cooldown
            if (!rateLimitService.allowOtpRequest(email)) {

                long remaining = Math.max(
                        rateLimitService.getRemainingCooldown(email),
                        1
                );

                return ResponseEntity.status(429)
                        .header(
                                "Retry-After",
                                String.valueOf(remaining)
                        )
                        .body(Map.of(
                                "error", "Please wait before requesting another OTP",
                                "retryAfter", remaining
                        ));
            }

            // STEP 2: Check existing user
            if (userRepository.existsByEmail(email)) {

                return ResponseEntity.badRequest()
                        .body(Map.of(
                                "error", "User already exists"
                        ));
            }

            // STEP 3: Generate and store OTP in Redis
            String otp = otpService.generateOtp(email);

            // STEP 4: Send email through Brevo
            boolean sent = emailService.sendOtpEmail(
                    email, otp
            );

            long remaining = rateLimitService
                    .getRemainingCooldown(email);

            if (!sent) {

                return ResponseEntity.status(502)
                        .body(Map.of(
                                "error", "Failed to send OTP",
                                "retryAfter", remaining
                        ));
            }

            // STEP 5: Return response to frontend
            return ResponseEntity.ok(
                    Map.of(
                            "message", "OTP sent successfully",
                            "retryAfter", remaining,
                            "expiresIn", 300
                    )
            );

        } catch (DataAccessException ex) {

            log.error("OTP storage or rate limit unavailable", ex);

            return ResponseEntity.status(503)
                    .body(Map.of(
                            "error", "Service temporarily unavailable"
                    ));

        } catch (Exception ex) {

            log.error("Error processing OTP request", ex);

            return ResponseEntity.internalServerError()
                    .body(Map.of(
                            "error", "Failed to process OTP request"
                    ));
        }
    }

    @Transactional
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtpAndRegister(
            @RequestBody Map<String, String> request,
            HttpServletResponse httpResponse
    ) {

        String email = request.get("email")
                .trim()
                .toLowerCase(Locale.ROOT);
        String otp = request.get("otp").trim();
        String name = request.get("name").trim();
        String password = request.get("password").trim();
        String role = request.get("role");

        log.info("Verifying OTP for email: {}", email);

        if (!otpService.isOtpValid(email, otp)) {

            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid or expired OTP");

            return ResponseEntity.badRequest().body(errorResponse);
        }

        if (userRepository.existsByEmail(email)) {

            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "User already exists");

            return ResponseEntity.badRequest().body(errorResponse);
        }

        User user = new User();

        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
// Public registration always creates a normal user
        user.setRole("USER");


        userRepository.save(user);

        // Generate JWT
        String token = jwtUtil.generateToken(
                user.getEmail(),
                user.getRole()
        );

        // Store JWT in HttpOnly cookie
        ResponseCookie cookie = ResponseCookie.from("access_token", token)
                .httpOnly(true)
                .secure(false) // true in production
                .path("/")
                .maxAge(Duration.ofDays(30))
                .sameSite("Lax")
                .build();

        httpResponse.addHeader(
                "Set-Cookie",
                cookie.toString()
        );

        // Return user information, NOT the JWT
        AuthUserResponse userResponse = new AuthUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole()
        );

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Registration successful");
        response.put("user", userResponse);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            HttpServletResponse response
    ) {
        ResponseCookie cookie = ResponseCookie.from("access_token", "")
                .httpOnly(true)
                .secure(false)
                .path("/")
                .maxAge(Duration.ZERO)
                .sameSite("lax")
                .build();

        response.addHeader("Set-Cookie", cookie.toString());

        return ResponseEntity.ok(
                Map.of("message", "Logged out successfully")
        );
    }

}