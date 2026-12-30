package com.tenpearls.contactmanagement.contact;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Contact CRUD through the real app (H2 database), including ownership and soft delete. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContactFlowIntegrationTest {

    private static final String CONTACTS_URL = "/api/contacts";
    private static final String AHMED = """
            {"firstName":"Ahmed","lastName":"Khan","address":"Karachi",
             "emails":[{"email":"ahmed@work.com","label":"WORK"},{"email":"ahmed@home.com","label":"HOME"}],
             "phones":[{"number":"+923001234567","label":"PERSONAL"}]}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** Plain SQL: soft-deleted contacts are invisible to the repository. Emails and phones cascade. */
    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM contacts");
        jdbcTemplate.update("DELETE FROM users");
    }

    @Test
    void createReadUpdateAndDeleteAContact() throws Exception {
        String token = register("crud@example.com");

        String created = mockMvc.perform(post(CONTACTS_URL).header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(AHMED))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("Ahmed"))
                .andExpect(jsonPath("$.emails[1].email").value("ahmed@home.com"))
                .andExpect(jsonPath("$.phones[0].label").value("PERSONAL"))
                .andReturn().getResponse().getContentAsString();
        String url = CONTACTS_URL + "/" + JsonPath.read(created, "$.id");

        mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("Karachi"))
                .andExpect(jsonPath("$.emails.length()").value(2));

        mockMvc.perform(put(url).header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"firstName":"Ahmed","emails":[{"email":"new@work.com","label":"WORK"}]}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(jsonPath("$.lastName").isEmpty())
                .andExpect(jsonPath("$.emails.length()").value(1))
                .andExpect(jsonPath("$.emails[0].email").value("new@work.com"))
                .andExpect(jsonPath("$.phones").isEmpty());

        mockMvc.perform(delete(url).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(url).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void otherUsersCannotSeeOrChangeTheContact() throws Exception {
        String ownerToken = register("owner@example.com");
        String otherToken = register("other@example.com");
        String created = mockMvc.perform(post(CONTACTS_URL).header(HttpHeaders.AUTHORIZATION, bearer(ownerToken))
                        .contentType(MediaType.APPLICATION_JSON).content(AHMED))
                .andReturn().getResponse().getContentAsString();
        String url = CONTACTS_URL + "/" + JsonPath.read(created, "$.id");

        mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(otherToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(put(url).header(HttpHeaders.AUTHORIZATION, bearer(otherToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":\"Hacked\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(url).header(HttpHeaders.AUTHORIZATION, bearer(otherToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ahmed"));
    }

    @Test
    void invalidContactIsRejectedWithFieldErrors() throws Exception {
        String token = register("invalid@example.com");

        mockMvc.perform(post(CONTACTS_URL).header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"firstName":" ",
                                 "emails":[{"email":"not-an-email","label":"WORK"}],
                                 "phones":[{"number":"12ab","label":null}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[*].field").value(containsInAnyOrder(
                        "firstName", "emails[0].email", "phones[0].number", "phones[0].label")));
    }

    @Test
    void nullListEntryIsAValidationErrorNotAServerError() throws Exception {
        String token = register("null@example.com");

        mockMvc.perform(post(CONTACTS_URL).header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"firstName":"Ahmed","emails":[null]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("emails[0]"));
    }

    @Test
    void contactsRequireAToken() throws Exception {
        mockMvc.perform(post(CONTACTS_URL).contentType(MediaType.APPLICATION_JSON).content(AHMED))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(CONTACTS_URL + "/1"))
                .andExpect(status().isUnauthorized());
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private String register(String email) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Contact","lastName":"Test","email":"%s","password":"contactPass1"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
}
