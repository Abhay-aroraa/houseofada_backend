
package com.example.houseofada.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtFilter jwtFilter;

    @Autowired
    private OAuth2SuccessHandler oAuth2SuccessHandler;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        CookieCsrfTokenRepository csrfRepository =
                CookieCsrfTokenRepository.withHttpOnlyFalse();

        csrfRepository.setCookieCustomizer(cookie -> cookie
                .sameSite("Lax")
                .secure(false)
                .path("/")
        );

        http
                .cors(cors -> cors.configurationSource(request -> {
                    var corsConfig =
                            new org.springframework.web.cors.CorsConfiguration();

                    corsConfig.setAllowedOrigins(List.of(
                            "http://localhost:5173",
                            "https://houseofada.vercel.app"

                    ));

                    corsConfig.setAllowedMethods(List.of(
                            "GET", "POST", "PUT", "PATCH",
                            "DELETE", "OPTIONS"
                    ));

                    corsConfig.setAllowedHeaders(List.of("*"));
                    corsConfig.setAllowCredentials(true);

                    return corsConfig;
                }))

                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                        .csrfTokenRequestHandler(
                                new CsrfTokenRequestAttributeHandler()
                        )
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/oauth2/**",
                                "/login/**",
                                "/auth/google",
                                "/auth/csrf",
                                "/auth/login"
                        ).permitAll()

                        .requestMatchers("/products/upload")
                        .hasRole("ADMIN")

                        .requestMatchers("/api/orders/admin/**")
                        .hasRole("ADMIN")

                        .requestMatchers("/api/admin/orders/**")
                        .hasRole("ADMIN")

                        .requestMatchers("/products/bulk-upload")
                        .hasRole("ADMIN")

                        .requestMatchers("/api/orders/**")
                        .authenticated()

                        .requestMatchers("/api/cart/**")
                        .authenticated()

                        .requestMatchers("/api/address/**")
                        .authenticated()

                        .requestMatchers("/auth/me")
                        .authenticated()

                        .requestMatchers("/api/wishlist/**")
                        .authenticated()

                        .requestMatchers("/api/payment/**")
                        .authenticated()

                        .anyRequest().permitAll()
                )

                .oauth2Login(oauth -> oauth
                        .successHandler(oAuth2SuccessHandler)
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )

                .addFilterBefore(
                        jwtFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
