package com.esd.roomswap;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * The "not the happy path" checks: every mistake a user (or a curious person with Postman)
 * can make should come back as a 4xx with an {"error": ...} message, never a 500.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:errortest;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ErrorHandlingTests {

    @Autowired MockMvc mvc;

    @Autowired Tokens tokens;

    private String khushi() {
        return tokens.student("khushi@iiitb.ac.in");
    }

    @Test
    void brokenJsonIs400() throws Exception {
        mvc.perform(post("/api/swaps").header("Authorization", khushi())
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void wrongTypeInBodyIs400() throws Exception {
        mvc.perform(post("/api/swaps").header("Authorization", khushi())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":\"abc\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingRecipientIs400WithTheFieldNamed() throws Exception {
        mvc.perform(post("/api/swaps").header("Authorization", khushi())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("recipientId")));
    }

    @Test
    void tooLongMessageIs400() throws Exception {
        String longMsg = "x".repeat(501);
        mvc.perform(post("/api/swaps").header("Authorization", khushi())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":2,\"applicantMessage\":\"" + longMsg + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nonNumericIdIs400() throws Exception {
        mvc.perform(post("/api/swaps/abc/accept").header("Authorization", khushi()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownRequestIs404() throws Exception {
        mvc.perform(post("/api/swaps/9999/accept").header("Authorization", khushi()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Swap request not found"));
    }

    @Test
    void unknownStudentIs404() throws Exception {
        mvc.perform(post("/api/swaps").header("Authorization", khushi())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":9999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void wrongMethodIs405() throws Exception {
        mvc.perform(get("/api/swaps/1/accept").header("Authorization", khushi()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void noTokenIs401WithJsonMessage() throws Exception {
        mvc.perform(get("/api/swaps/incoming"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Please log in first"));
    }

    @Test
    void garbageTokenIs401() throws Exception {
        mvc.perform(get("/api/swaps/incoming").header("Authorization", "Bearer not.a.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void emptyGoogleLoginIs400() throws Exception {
        mvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
