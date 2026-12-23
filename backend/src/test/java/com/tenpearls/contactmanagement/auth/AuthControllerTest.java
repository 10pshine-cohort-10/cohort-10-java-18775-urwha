package com.tenpearls.contactmanagement.auth;

import com.tenpearls.contactmanagement.auth.controller.AuthController;
import com.tenpearls.contactmanagement.auth.dto.AuthResponse;
import com.tenpearls.contactmanagement.auth.dto.LoginRequest;
import com.tenpearls.contactmanagement.auth.dto.RegisterRequest;
import com.tenpearls.contactmanagement.auth.service.AuthService;
import com.tenpearls.contactmanagement.common.exception.ConflictException;
import com.tenpearls.contactmanagement.common.exception.UnauthorizedException;
import com.tenpearls.contactmanagement.security.SecurityConfig;
import com.tenpearls.contactmanagement.security.SecurityErrorHandler;
import com.tenpearls.contactmanagement.user.dto.UserResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class}) // real rules: register and login are public
@ActiveProfiles("test")
class AuthControllerTest {

    private static final String REGISTER_URL = "/api/auth/register";
    private static final String LOGIN_URL = "/api/auth/login";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void validRegistrationReturns201WithTokenAndNoPassword() throws Exception {
        when(authService.register(any())).thenReturn(authResponse("urwha@example.com", null));

        mockMvc.perform(post(REGISTER_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Urwha","lastName":"Nisar","email":"urwha@example.com","password":"secret123"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("token-value"))
                .andExpect(jsonPath("$.expiresAt").value("2030-01-01T00:00:00Z"))
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.email").value("urwha@example.com"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void invalidFieldsReturn400WithFieldErrors() throws Exception {
        mockMvc.perform(post(REGISTER_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"","lastName":"Nisar","email":"not-an-email","phone":"12ab","password":"short"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[*].field")
                        .value(containsInAnyOrder("firstName", "email", "phone", "password", "password")));
        verifyNoInteractions(authService);
    }

    @Test
    void missingEmailAndPhoneReturns400() throws Exception {
        mockMvc.perform(post(REGISTER_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Urwha","lastName":"Nisar","email":"","password":"secret123"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("emailOrPhoneProvided"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("email or phone is required"));
        verifyNoInteractions(authService);
    }

    @Test
    void paddedValuesAreNormalizedBeforeValidation() throws Exception {
        when(authService.register(any())).thenReturn(authResponse("urwha@example.com", "03001234567"));

        mockMvc.perform(post(REGISTER_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":" Urwha ","lastName":"Nisar","email":" Urwha@Example.com ",
                         "phone":" 03001234567 ","password":"secret123"}
                        """))
                .andExpect(status().isCreated());

        ArgumentCaptor<RegisterRequest> sent = ArgumentCaptor.forClass(RegisterRequest.class);
        verify(authService).register(sent.capture());
        assertThat(sent.getValue().firstName()).isEqualTo("Urwha");
        assertThat(sent.getValue().email()).isEqualTo("urwha@example.com");
        assertThat(sent.getValue().phone()).isEqualTo("03001234567");
    }

    @Test
    void whitespaceOnlyPhoneCountsAsMissing() throws Exception {
        mockMvc.perform(post(REGISTER_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Urwha","lastName":"Nisar","phone":"   ","password":"secret123"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field").value(containsInAnyOrder("emailOrPhoneProvided")));
        verifyNoInteractions(authService);
    }

    @Test
    void passwordOverBcryptByteLimitReturns400() throws Exception {
        String password = "a1" + "\uD83D\uDE00".repeat(30); // 30 emoji: 62 chars but 122 UTF-8 bytes
        mockMvc.perform(post(REGISTER_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Urwha","lastName":"Nisar","email":"urwha@example.com","password":"%s"}
                        """.formatted(password)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field")
                        .value(containsInAnyOrder("passwordWithinBcryptLimit")));
        verifyNoInteractions(authService);
    }

    @Test
    void unacceptableResponseFormatIsRejectedBeforeSaving() throws Exception {
        mockMvc.perform(post(REGISTER_URL).contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_XML).content("""
                        {"firstName":"Urwha","lastName":"Nisar","email":"urwha@example.com","password":"secret123"}
                        """))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.code").value("NOT_ACCEPTABLE"));
        verifyNoInteractions(authService);
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        when(authService.register(any())).thenThrow(new ConflictException("Email is already registered"));

        mockMvc.perform(post(REGISTER_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Urwha","lastName":"Nisar","email":"urwha@example.com","password":"secret123"}
                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Email is already registered"));
    }

    @Test
    void validLoginReturns200WithToken() throws Exception {
        when(authService.login(any())).thenReturn(authResponse("urwha@example.com", null));

        mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"emailOrPhone":" Urwha@Example.com ","password":"secret123"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("token-value"));

        ArgumentCaptor<LoginRequest> sent = ArgumentCaptor.forClass(LoginRequest.class);
        verify(authService).login(sent.capture());
        assertThat(sent.getValue().emailOrPhone()).isEqualTo("urwha@example.com");
    }

    @Test
    void blankLoginFieldsReturn400() throws Exception {
        mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"emailOrPhone":"  ","password":""}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field").value(containsInAnyOrder("emailOrPhone", "password")));
        verifyNoInteractions(authService);
    }

    @Test
    void wrongCredentialsReturn401() throws Exception {
        when(authService.login(any())).thenThrow(new UnauthorizedException("Invalid email/phone or password"));

        mockMvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content("""
                        {"emailOrPhone":"urwha@example.com","password":"wrong-pass1"}
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Invalid email/phone or password"));
    }

    private static AuthResponse authResponse(String email, String phone) {
        return new AuthResponse("token-value", Instant.parse("2030-01-01T00:00:00Z"),
                new UserResponse(1L, "Urwha", "Nisar", email, phone));
    }
}