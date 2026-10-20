package com.example.houseofada.controller;

import com.example.houseofada.dto.AuthUserResponse;
import com.example.houseofada.dto.GoogleAuthRequest;
import com.example.houseofada.dto.GoogleAuthResponse;
import com.example.houseofada.model.User;
import com.example.houseofada.repository.UserRepository;
import com.example.houseofada.service.GoogleAuthService;
import com.example.houseofada.security.JwtUtil;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.UUID;


@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class GoogleAuthController {

    private final GoogleAuthService googleAuthService;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/google")
    public ResponseEntity<GoogleAuthResponse> googleLogin(
            @RequestBody GoogleAuthRequest request,
            HttpServletResponse response
    ) {

        // 1. Verify Google credential
        GoogleIdToken.Payload payload =
                googleAuthService.verifyGoogleToken(
                        request.credential()
                );

        String email = payload.getEmail();
        String name = (String) payload.get("name");
        String googleId = payload.getSubject();

        // 2. Find existing user
        User user = userRepository
                .findByEmail(email)
                .orElseGet(() -> {

                    User newUser = User.builder()
                            .name(name)
                            .email(email)
                            .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                            .role("USER")
                            .enabled(true)
                            .provider("GOOGLE")
                            .providerId(googleId)
                            .build();

                    return userRepository.save(newUser);
                });

        // 3. Generate YOUR application's JWT
        String token = jwtUtil.generateToken(
                user.getEmail(),
                user.getRole()
        );

        // 4. Put JWT in HttpOnly cookie
        ResponseCookie cookie = ResponseCookie
                .from("access_token", token)
                .httpOnly(true)
                .secure(false) // true in production
                .path("/")
                .maxAge(Duration.ofDays(30))
                .sameSite("Lax")
                .build();

        response.addHeader(
                "Set-Cookie",
                cookie.toString()
        );

        // 5. Return user information ONLY
        AuthUserResponse userResponse =
                new AuthUserResponse(
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getRole()
                );

        return ResponseEntity.ok(
                new GoogleAuthResponse(userResponse)
        );
    }
}