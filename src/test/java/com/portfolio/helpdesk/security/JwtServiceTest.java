package com.portfolio.helpdesk.security;

import com.portfolio.helpdesk.domain.Role;
import com.portfolio.helpdesk.domain.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "test-secret-with-at-least-32-characters";
    private final User user = new User("Ana", "ana@mail.com", "hashed", Role.CUSTOMER);

    @Test
    void generatedTokenContainsUserEmail() {
        JwtService jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofHours(1)));

        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractEmail(token)).isEqualTo("ana@mail.com");
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService issuer = new JwtService(new JwtProperties("another-secret-with-32-characters-xx", Duration.ofHours(1)));
        JwtService verifier = new JwtService(new JwtProperties(SECRET, Duration.ofHours(1)));

        String token = issuer.generateToken(user);

        assertThatThrownBy(() -> verifier.extractEmail(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofSeconds(-1)));

        String token = jwtService.generateToken(user);

        assertThatThrownBy(() -> jwtService.extractEmail(token)).isInstanceOf(ExpiredJwtException.class);
    }
}
