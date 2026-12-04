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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Registration and login rules.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException(email);
        }

        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()), Role.CUSTOMER);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(normalize(request.email()))
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }

        return TokenResponse.bearer(jwtService.generateToken(user), jwtService.expirationInSeconds());
    }

    /** "John@Mail.com " and "john@mail.com" must be the same account. */
    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
