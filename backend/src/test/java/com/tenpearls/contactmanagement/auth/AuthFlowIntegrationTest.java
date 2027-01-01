package com.tenpearls.contactmanagement.auth;

import com.jayway.jsonpath.JsonPath;
import com.tenpearls.contactmanagement.security.JwtService;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Register, log in and call a protected endpoint against the real app (H2 database). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    private static final String ME_URL = "/api/users/me";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @AfterEach
    void cleanUp() {
        userRepository.deleteAll();
    }

    @Test
    void registerThenLoginThenReadOwnProfile() throws Exception {
        String registerToken = register("flow@example.com", "flowPass1");

        mockMvc.perform(get(ME_URL).header(HttpHeaders.AUTHORIZATION, "Bearer " + registerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("flow@example.com"));

        String loginBody = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailOrPhone":"FLOW@example.com","password":"flowPass1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("flow@example.com"))
                .andReturn().getResponse().getContentAsString();
        String loginToken = JsonPath.read(loginBody, "$.accessToken");

        mockMvc.perform(get(ME_URL).header(HttpHeaders.AUTHORIZATION, "Bearer " + loginToken))
                .andExpect(status().isOk());
    }

    @Test
    void changedPasswordReplacesTheOldOne() throws Exception {
        String token = register("change@example.com", "oldPass1");

        mockMvc.perform(put("/api/users/me/password").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"currentPassword":"oldPass1","newPassword":"newPass1"}
                                """))
                .andExpect(status().isNoContent());

        login("change@example.com", "oldPass1").andExpect(status().isUnauthorized());
        login("change@example.com", "newPass1").andExpect(status().isOk());
    }

    @Test
    void changePasswordRejectsWrongCurrentAndWeakNewPassword() throws Exception {
        String token = register("reject@example.com", "oldPass1");

        mockMvc.perform(put("/api/users/me/password").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"currentPassword":"wrongPass1","newPassword":"newPass1"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Current password is incorrect"));

        mockMvc.perform(put("/api/users/me/password").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"currentPassword":"oldPass1","newPassword":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"));

        login("reject@example.com", "oldPass1").andExpect(status().isOk());
    }

    @Test
    void changePasswordWithoutTokenReturns401() throws Exception {
        mockMvc.perform(put("/api/users/me/password").contentType(MediaType.APPLICATION_JSON).content("""
                        {"currentPassword":"oldPass1","newPassword":"newPass1"}
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        register("wrong@example.com", "rightPass1");

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"emailOrPhone":"wrong@example.com","password":"wrongPass1"}
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void fiveFailedLoginsBlockEvenTheRightPassword() throws Exception {
        register("locked@example.com", "rightPass1");
        for (int i = 0; i < 5; i++) {
            login("locked@example.com", "wrongPass1").andExpect(status().isUnauthorized());
        }

        login("locked@example.com", "rightPass1")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void loginWithPasswordOverBcryptByteLimitReturns401NotServerError() throws Exception {
        register("long@example.com", "rightPass1");
        String password = "a1" + "\uD83D\uDE00".repeat(30); // 62 chars but 122 UTF-8 bytes

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"emailOrPhone":"long@example.com","password":"%s"}
                        """.formatted(password)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingTokenReturns401InStandardFormat() throws Exception {
        mockMvc.perform(get(ME_URL))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.path").value(ME_URL));
    }

    @Test
    void malformedTokenReturns401() throws Exception {
        mockMvc.perform(get(ME_URL).header(HttpHeaders.AUTHORIZATION, "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        Instant issued = Instant.now().minus(Duration.ofHours(2));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1")
                .issuedAt(issued)
                .expiresAt(issued.plus(Duration.ofHours(1)))
                .build();
        String expired = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        mockMvc.perform(get(ME_URL).header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void validTokenForDeletedUserReturns404() throws Exception {
        String token = jwtService.issueToken(Long.MAX_VALUE).getTokenValue();

        mockMvc.perform(get(ME_URL).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void corsAllowsTheConfiguredFrontendOrigin() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }

    @Test
    void corsRejectsOtherOrigins() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    private ResultActions login(String emailOrPhone, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"emailOrPhone":"%s","password":"%s"}
                """.formatted(emailOrPhone, password)));
    }

    private String register(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Flow","lastName":"Test","email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
}
