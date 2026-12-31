package com.tenpearls.contactmanagement.auth.service;

import com.tenpearls.contactmanagement.auth.dto.AuthResponse;
import com.tenpearls.contactmanagement.auth.dto.LoginRequest;
import com.tenpearls.contactmanagement.auth.dto.RegisterRequest;
import com.tenpearls.contactmanagement.common.exception.ConflictException;
import com.tenpearls.contactmanagement.common.exception.UnauthorizedException;
import com.tenpearls.contactmanagement.security.JwtService;
import com.tenpearls.contactmanagement.user.dto.UserResponse;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptLimiter loginAttemptLimiter;

    /**
     * Creates an account and logs it in. Duplicate email or phone gives a 409; the unique indexes on
     * {@code users} still catch two identical sign-ups racing each other.
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email();
        String phone = request.phone();

        if (email != null && userRepository.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }
        if (phone != null && userRepository.existsByPhone(phone)) {
            throw new ConflictException("Phone number is already registered");
        }

        User user = userRepository.save(new User(request.firstName(), request.lastName(),
                email, phone, passwordEncoder.encode(request.password())));
        log.info("User registered, id={}", user.getId());
        return authResponse(user);
    }

    /**
     * Same message for unknown user and wrong password, so it doesn't say which one was wrong.
     * Repeated failures are blocked for a while (see LoginAttemptLimiter). An existing account is
     * counted by its id, so every spelling the database matches to it shares one limit.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String emailOrPhone = request.emailOrPhone();
        Optional<User> found = emailOrPhone.contains("@")
                ? userRepository.findByEmail(emailOrPhone)
                : userRepository.findByPhone(emailOrPhone);
        String limiterKey = found.map(candidate -> "id:" + candidate.getId()).orElse("login:" + emailOrPhone);
        loginAttemptLimiter.acquire(limiterKey);

        User user = found
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email/phone or password"));
        loginAttemptLimiter.reset(limiterKey);
        log.info("User logged in, id={}", user.getId());
        return authResponse(user);
    }

    private AuthResponse authResponse(User user) {
        Jwt token = jwtService.issueToken(user.getId());
        return new AuthResponse(token.getTokenValue(), token.getExpiresAt(), UserResponse.from(user));
    }
}
