package com.portfolio.helpdesk.config;

import com.portfolio.helpdesk.repository.UserRepository;
import com.portfolio.helpdesk.security.JwtAuthenticationFilter;
import com.portfolio.helpdesk.security.JwtService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Security rules of the API.
 *
 * - Stateless: no HTTP session; every request must carry its JWT.
 * - CSRF disabled: CSRF attacks rely on browser cookies, and this API does not use cookies.
 * - Public: auth endpoints, Swagger and health. Everything else needs a valid token.
 * - Role rules per endpoint (403 when the role is not allowed).
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/api/auth/**",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/actuator/health/**",
            "/error"
    };

    /**
     * Rules are checked from top to bottom; the first matching rule wins.
     * "Who sees which ticket" is not here: it depends on the ticket data, so it lives in the
     * domain/service (Ticket.isVisibleTo and TicketSpecifications.visibleTo).
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtService jwtService,
                                                   UserRepository userRepository,
                                                   AuthenticationEntryPoint authenticationEntryPoint,
                                                   AccessDeniedHandler accessDeniedHandler) {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        // Only customers open tickets.
                        .requestMatchers(HttpMethod.POST, "/api/tickets").hasRole("CUSTOMER")
                        // Only technicians and admins handle tickets.
                        .requestMatchers(HttpMethod.PATCH, "/api/tickets/*/status", "/api/tickets/*/technician")
                        .hasAnyRole("TECHNICIAN", "ADMIN")
                        // Only admins delete.
                        .requestMatchers(HttpMethod.DELETE, "/api/tickets/*").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userRepository),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    /**
     * Called when an anonymous request hits a protected endpoint.
     * Instead of writing JSON by hand, it forwards the error to GlobalExceptionHandler,
     * so 401 responses use the same ApiError format as every other error.
     */
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        return (request, response, exception) -> resolver.resolveException(request, response, null, exception);
    }

    /**
     * Called when an authenticated user lacks the required role (e.g. a customer changing a status).
     * Also forwarded to GlobalExceptionHandler, which answers 403 in the ApiError format.
     */
    @Bean
    public AccessDeniedHandler accessDeniedHandler(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) {
        return (request, response, exception) -> resolver.resolveException(request, response, null, exception);
    }

    /** BCrypt: slow on purpose and with a random salt, which makes stolen hashes hard to crack. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
