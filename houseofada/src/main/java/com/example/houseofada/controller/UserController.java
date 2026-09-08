package com.example.houseofada.controller;

import com.example.houseofada.model.AuthRequest;
import com.example.houseofada.model.Product;
import com.example.houseofada.model.User;
import com.example.houseofada.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@Slf4j
@RequestMapping("/auth")
@CrossOrigin(origins = "*")

public class UserController {

    private final UserService userService;
    private final OtpService otpService;
    private final EmailService emailService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserController(UserService userService, OtpService otpService,
                          EmailService emailService, UserRepository userRepository,
                          PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userService = userService;
        this.otpService = otpService;
        this.emailService = emailService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    // ✅ LOGIN
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody AuthRequest request) throws InvalidCredentialsException {
        log.info("Received login request for email: {}", request.getEmail());

        Map<String, Object> response = userService.loginUser(request);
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
    public void deleteUser(@PathVariable Long userId) {
        log.info("Request to delete user with ID: {}", userId);
        userService.deleteUserById(userId);
        log.info("user deleted successfully: {}", userId);
    }


    @PostMapping("/send-otp")
public ResponseEntity<Map<String, String>> sendOtp(
        @RequestBody Map<String, String> request) {

    String email = request.get("email");

    String otp = otpService.generateOtp(email);

    boolean sent = emailService.sendOtpEmail(email, otp);

    Map<String, String> response = new HashMap<>();

    if (sent) {
        response.put("message", "OTP sent successfully");
        return ResponseEntity.ok(response);
    } else {
        response.put("message", "Failed to send OTP email");

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }
};



    @Transactional
    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, String>> verifyOtpAndRegister(@RequestBody Map<String, String> request) {

        String email = request.get("email").trim();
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

        if (role == null || role.isEmpty())
            role = "USER";

        user.setRole(role.equalsIgnoreCase("ADMIN") ? "ADMIN" : "USER");

        userRepository.save(user);

        String token = jwtUtil.generateToken(user.getEmail(), user.getRole());

        return ResponseEntity.ok(Map.of("token", token));
    }
}
