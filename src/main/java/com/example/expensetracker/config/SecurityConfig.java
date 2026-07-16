package com.example.expensetracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * The rulebook for the whole app's security. It answers:
 *   - Which URLs are public vs. which need a login?    (the filter chain below)
 *   - How are passwords hashed?                         (BCrypt)
 *   - How is a login request checked?                   (AuthenticationManager)
 */
@Configuration
@EnableMethodSecurity   // turns on @PreAuthorize on controller/service methods
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // We're a token-based API, not a browser-form app, so disable CSRF...
                .csrf(AbstractHttpConfigurer::disable)
                // ...and don't keep server-side sessions: every request proves itself with its token.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Who can reach what:
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/api/health").permitAll() // public
                        // The API docs pages (Swagger UI) are public too — they only *describe* the
                        // API; calling the real endpoints from them still requires a token.
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // The web frontend (static files from src/main/resources/static). Anyone
                        // may LOAD the page — but the data it shows still comes from the
                        // protected /api/** endpoints, so you see nothing until you log in.
                        .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
                        .anyRequest().authenticated())                              // everything else needs a token
                // Clean JSON instead of Spring's default blank 403 page:
                .exceptionHandling(ex -> ex
                        // No/!invalid token on a protected endpoint -> 401 Unauthorized
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(401);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"status\":401,\"error\":\"Authentication required\"}");
                        })
                        // Logged in but lacking the right role -> 403 Forbidden (matters on Day 5)
                        .accessDeniedHandler((request, response, deniedException) -> {
                            response.setStatus(403);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"status\":403,\"error\":\"Access denied\"}");
                        }))
                // Run our JWT check before Spring's normal username/password check.
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /** BCrypt: a slow, salted, one-way hash made for passwords. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** The component that actually verifies an email+password at login time. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
