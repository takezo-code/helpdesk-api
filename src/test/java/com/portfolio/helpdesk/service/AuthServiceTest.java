package com.portfolio.helpdesk.service;

import com.portfolio.helpdesk.domain.Role;
import com.portfolio.helpdesk.domain.User;
import com.portfolio.helpdesk.dto.LoginRequest;
import com.portfolio.helpdesk.dto.RegisterRequest;
import com.portfolio.helpdesk.dto.TokenResponse;
import com.portfolio.helpdesk.dto.UserResponse;
import com.portfolio.helpdesk.exception.EmailAlreadyUsedException;
import com.portfolio.helpdesk.exception.InvalidCredentialsException;
import com.portfolio.helpdesk.repository.UserRepository;
import com.portfolio.helpdesk.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests: no Spring, no database. Dependencies are Mockito mocks, so each test
 * checks only the rules inside AuthService.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerCreatesCustomerWithHashedPasswordAndNormalizedEmail() {
        when(userRepository.existsByEmail("ana@mail.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = authService.register(new RegisterRequest("Ana", " Ana@Mail.com ", "secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(response.email()).isEqualTo("ana@mail.com");
        assertThat(response.role()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("ana@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("Ana", "ana@mail.com", "secret123")))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginReturnsTokenWhenPasswordMatches() {
        User user = new User("Ana", "ana@mail.com", "hashed", Role.CUSTOMER);
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("jwt-token");
        when(jwtService.expirationInSeconds()).thenReturn(7200L);

        TokenResponse response = authService.login(new LoginRequest("ana@mail.com", "secret123"));

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.type()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(7200L);
    }

    @Test
    void loginFailsWithWrongPassword() {
        User user = new User("Ana", "ana@mail.com", "hashed", Role.CUSTOMER);
        when(userRepository.findByEmail("ana@mail.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-pass", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("ana@mail.com", "wrong-pass")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginFailsWithUnknownEmail() {
        when(userRepository.findByEmail("nobody@mail.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@mail.com", "secret123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
