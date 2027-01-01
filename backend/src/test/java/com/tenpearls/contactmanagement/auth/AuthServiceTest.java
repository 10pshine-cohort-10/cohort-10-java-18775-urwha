package com.tenpearls.contactmanagement.auth;

import com.tenpearls.contactmanagement.auth.dto.AuthResponse;
import com.tenpearls.contactmanagement.auth.dto.LoginRequest;
import com.tenpearls.contactmanagement.auth.dto.RegisterRequest;
import com.tenpearls.contactmanagement.auth.service.AuthService;
import com.tenpearls.contactmanagement.auth.service.LoginAttemptLimiter;
import com.tenpearls.contactmanagement.common.exception.ConflictException;
import com.tenpearls.contactmanagement.common.exception.TooManyRequestsException;
import com.tenpearls.contactmanagement.common.exception.UnauthorizedException;
import com.tenpearls.contactmanagement.security.JwtService;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Jwt TOKEN = Jwt.withTokenValue("token-value")
            .header("alg", "HS256")
            .subject("1")
            .expiresAt(Instant.parse("2030-01-01T00:00:00Z"))
            .build();

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private LoginAttemptLimiter loginAttemptLimiter;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerStoresNormalizedInputAndHashedPasswordAndReturnsToken() {
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.issueToken(any())).thenReturn(TOKEN);

        AuthResponse response = authService.register(
                new RegisterRequest("  Urwha ", " Nisar", "  Urwha@Example.COM ", "", "secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        User user = saved.getValue();
        assertThat(user.getFirstName()).isEqualTo("Urwha");
        assertThat(user.getLastName()).isEqualTo("Nisar");
        assertThat(user.getEmail()).isEqualTo("urwha@example.com");
        assertThat(user.getPhone()).isNull();
        assertThat(user.getPasswordHash()).isEqualTo("hashed");
        assertThat(response.accessToken()).isEqualTo("token-value");
        assertThat(response.expiresAt()).isEqualTo(TOKEN.getExpiresAt());
        assertThat(response.user().email()).isEqualTo("urwha@example.com");
    }

    @Test
    void registerWithPhoneOnlySkipsEmailCheck() {
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.issueToken(any())).thenReturn(TOKEN);

        AuthResponse response = authService.register(
                new RegisterRequest("Urwha", "Nisar", null, "+923001234567", "secret123"));

        assertThat(response.user().phone()).isEqualTo("+923001234567");
        assertThat(response.user().email()).isNull();
        verify(userRepository, never()).existsByEmail(any());
    }

    @Test
    void duplicateEmailIsRejected() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Urwha", "Nisar", "Taken@example.com", null, "secret123")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Email is already registered");
        verify(userRepository, never()).save(any());
    }

    @Test
    void duplicatePhoneIsRejected() {
        when(userRepository.existsByPhone("03001234567")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Urwha", "Nisar", null, "03001234567", "secret123")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Phone number is already registered");
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginWithEmailIgnoresCaseAndReturnsToken() {
        User user = new User("Urwha", "Nisar", "urwha@example.com", null, "hashed");
        when(userRepository.findByEmail("urwha@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtService.issueToken(any())).thenReturn(TOKEN);

        AuthResponse response = authService.login(new LoginRequest(" Urwha@Example.com ", "secret123"));

        assertThat(response.accessToken()).isEqualTo("token-value");
        assertThat(response.user().email()).isEqualTo("urwha@example.com");
        verify(loginAttemptLimiter).acquire("id:" + user.getId());
        verify(loginAttemptLimiter).reset("id:" + user.getId());
    }

    @Test
    void loginWithPhoneLooksUpByPhone() {
        User user = new User("Urwha", "Nisar", null, "03001234567", "hashed");
        when(userRepository.findByPhone("03001234567")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtService.issueToken(any())).thenReturn(TOKEN);

        AuthResponse response = authService.login(new LoginRequest("03001234567", "secret123"));

        assertThat(response.user().phone()).isEqualTo("03001234567");
        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void loginWithWrongPasswordIsRejected() {
        User user = new User("Urwha", "Nisar", "urwha@example.com", null, "hashed");
        when(userRepository.findByEmail("urwha@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-pass1", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("urwha@example.com", "wrong-pass1")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email/phone or password");
        verify(jwtService, never()).issueToken(any());
        verify(loginAttemptLimiter).acquire("id:" + user.getId());
        verify(loginAttemptLimiter, never()).reset(any());
    }

    @Test
    void loginWithUnknownUserGivesSameErrorAsWrongPassword() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "secret123")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email/phone or password");
        verify(loginAttemptLimiter).acquire("login:nobody@example.com");
    }

    @Test
    void blockedLoginIsRejectedBeforeCheckingThePassword() {
        User user = new User("Urwha", "Nisar", "urwha@example.com", null, "hashed");
        when(userRepository.findByEmail("urwha@example.com")).thenReturn(Optional.of(user));
        doThrow(new TooManyRequestsException("Too many failed login attempts. Try again in 15 minutes."))
                .when(loginAttemptLimiter).acquire("id:" + user.getId());

        assertThatThrownBy(() -> authService.login(new LoginRequest("urwha@example.com", "secret123")))
                .isInstanceOf(TooManyRequestsException.class);
        verifyNoInteractions(passwordEncoder, jwtService);
    }
}
