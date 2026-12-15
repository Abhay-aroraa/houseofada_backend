package com.example.houseofada.security;

import com.example.houseofada.model.User;
import com.example.houseofada.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
@Slf4j
public class JwtFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        String token = null;
        String email = null;

        // 1️⃣ First check Authorization header
        if (authHeader != null && authHeader.startsWith("Bearer ")) {

            token = authHeader.substring(7);

            try {
                email = jwtUtil.extractUsername(token);
            } catch (Exception e) {
                log.error("JWT extraction failed: {}", e.getMessage());
                response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Invalid or expired token"
                );
                return;
            }
        }

        // 2️⃣ If no Authorization header, check access_token cookie
        if (token == null && request.getCookies() != null) {

            for (Cookie cookie : request.getCookies()) {

                if ("access_token".equals(cookie.getName())) {

                    log.info("access_token cookie FOUND");

                    token = cookie.getValue();

                    try {
                        email = jwtUtil.extractUsername(token);
                    } catch (Exception e) {
                        log.error("JWT extraction from cookie failed: {}", e.getMessage());
                        response.sendError(
                                HttpServletResponse.SC_UNAUTHORIZED,
                                "Invalid or expired token"
                        );
                        return;
                    }

                    break;
                }
            }
        }

        // 3️⃣ If we have a valid email, authenticate the user
        if (email != null) {

            Optional<User> userOptional =
                    userRepository.findByEmail(email);

            if (userOptional.isEmpty()) {

                log.warn("User not found for email: {}", email);

                response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "User not found"
                );
                return;
            }

            User user = userOptional.get();
            String role = user.getRole().toString();

            String authority = role.startsWith("ROLE_")
                    ? role
                    : "ROLE_" + role;

            UserDetails userDetails =
                    org.springframework.security.core.userdetails.User
                            .withUsername(user.getEmail())
                            .password("")
                            .authorities(authority)
                            .build();

            if (jwtUtil.validateToken(token, userDetails)) {

                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                authToken.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                );

                SecurityContextHolder
                        .getContext()
                        .setAuthentication(authToken);

                log.info("User authenticated: {}", email);

            } else {

                log.warn("JWT validation failed for user: {}", email);

                response.sendError(
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Invalid token"
                );
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}