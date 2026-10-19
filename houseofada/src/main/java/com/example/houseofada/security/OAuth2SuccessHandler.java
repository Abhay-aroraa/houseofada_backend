package com.example.houseofada.security;

import com.example.houseofada.model.User;
import com.example.houseofada.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;

@Component
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    @Value("${APP_URL}")
    private String frontendUrl;

    public OAuth2SuccessHandler(
            UserRepository userRepository,
            JwtUtil jwtUtil
    ) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }



    @Override

    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {

        OAuth2AuthenticationToken oauthToken =
                (OAuth2AuthenticationToken) authentication;

        OAuth2User oauthUser = oauthToken.getPrincipal();

        System.out.println(oauthUser);

        String email = oauthUser.getAttribute("email");
        String name = oauthUser.getAttribute("name");
        String googleId = oauthUser.getAttribute("sub");



        Optional<User> existingUser =
                userRepository.findByEmail(email);
        if (existingUser.isPresent()) {

            User user = existingUser.get();

            System.out.println("Existing user found: " + user.getEmail());

            String token = jwtUtil.generateToken(
                    user.getEmail(),
                    user.getRole()
            );

            ResponseCookie cookie = ResponseCookie.from("access_token", token)
                    .httpOnly(true)
                    .secure(true) // true in production with HTTPS
                    .path("/")
                    .maxAge(60 * 60)
                    .sameSite("None")
                    .build();

            response.addHeader("Set-Cookie", cookie.toString());

            response.sendRedirect(frontendUrl);

        }else {

            User user = User.builder()
                    .name(name)
                    .email(email)
                    .password(null)
                    .role("USER")
                    .enabled(true)
                    .provider("GOOGLE")
                    .providerId(googleId)
                    .build();

            userRepository.save(user);

            System.out.println("New Google user created: " + email);

            String token = jwtUtil.generateToken(
                    user.getEmail(),
                    user.getRole()
            );

            ResponseCookie cookie = ResponseCookie.from("access_token", token)
                    .httpOnly(true)
                    .secure(true)
                    .path("/")
                    .maxAge(60 * 60)
                    .sameSite("None")
                    .build();

            response.addHeader("Set-Cookie", cookie.toString());

            response.sendRedirect(frontendUrl);
        }
    }
    }

