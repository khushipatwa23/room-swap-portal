package com.esd.roomswap;

import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.security.GoogleTokenVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Google login with roles. We fake Google's answer (which email the token belongs to)
 * and check that our side hands out the right role, or refuses.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:googletest;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class GoogleLoginTests {

    @Autowired MockMvc mvc;
    @MockBean GoogleTokenVerifier google;

    private org.springframework.test.web.servlet.ResultActions loginWith(String credential) throws Exception {
        return mvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON)
                .content("{\"credential\":\"" + credential + "\"}"));
    }

    @Test
    void wardenEmailGetsAdminRole() throws Exception {
        when(google.verifyAndGetEmail("warden-token")).thenReturn("warden@iiitb.ac.in");
        loginWith("warden-token")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.admin.name").value("Hostel Warden"));
    }

    @Test
    void studentEmailGetsUserRole() throws Exception {
        when(google.verifyAndGetEmail("khushi-token")).thenReturn("khushi@iiitb.ac.in");
        loginWith("khushi-token")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.student.room.roomNumber").value("101"));
    }

    @Test
    void emailMatchIgnoresCase() throws Exception {
        when(google.verifyAndGetEmail("caps")).thenReturn("Khushi@IIITB.ac.in");
        loginWith("caps").andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void unknownGoogleAccountIs403() throws Exception {
        when(google.verifyAndGetEmail("stranger")).thenReturn("someone@gmail.com");
        loginWith("stranger")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("The Google account someone@gmail.com isn't registered in the hostel portal"));
    }

    @Test
    void fakeTokenIs401() throws Exception {
        when(google.verifyAndGetEmail(anyString()))
                .thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "Google sign-in was not valid for this app"));
        loginWith("forged").andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFromLoginWorksOnTheApi() throws Exception {
        when(google.verifyAndGetEmail("priti-token")).thenReturn("priti@iiitb.ac.in");
        String body = loginWith("priti-token").andReturn().getResponse().getContentAsString();
        String token = new com.fasterxml.jackson.databind.ObjectMapper().readTree(body).get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Priti"));
    }
}
