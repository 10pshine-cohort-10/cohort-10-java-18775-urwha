package com.tenpearls.contactmanagement.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityErrorHandlerTest {

    private final SecurityErrorHandler handler =
            new SecurityErrorHandler(new ObjectMapper().registerModule(new JavaTimeModule()));

    @Test
    void accessDeniedReturns403InStandardFormat() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/contacts/1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(request, response, new AccessDeniedException("denied"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).isEqualTo("application/json");
        assertThat(response.getContentAsString())
                .contains("\"code\":\"FORBIDDEN\"")
                .contains("\"path\":\"/api/contacts/1\"");
    }
}
