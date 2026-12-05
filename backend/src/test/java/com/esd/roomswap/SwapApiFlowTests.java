package com.esd.roomswap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
 * Runs the whole 7.2 story over HTTP, the same way the React app does it:
 * Khushi logs in and asks Priti, Priti logs in, sees it, accepts, rooms flip.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:flowtest;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class SwapApiFlowTests {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private JsonNode login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body);
    }

    private String bearer(JsonNode loginResponse) {
        return "Bearer " + loginResponse.get("token").asText();
    }

    @Test
    void khushiAsksPritiAndPritiAccepts() throws Exception {
        JsonNode khushi = login("khushi@iiitb.ac.in");
        JsonNode priti = login("priti@iiitb.ac.in");
        long pritiId = priti.get("student").get("id").asLong();

        String created = mvc.perform(post("/api/swaps").header("Authorization", bearer(khushi))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":" + pritiId + ",\"message\":\"want the corner room?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        long requestId = json.readTree(created).get("id").asLong();

        // Priti "logs in" and should see it waiting
        mvc.perform(get("/api/swaps/incoming").header("Authorization", bearer(priti)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].requester.name").value("Khushi"))
                .andExpect(jsonPath("$[0].message").value("want the corner room?"));

        // Khushi can't accept her own request
        mvc.perform(post("/api/swaps/" + requestId + "/accept").header("Authorization", bearer(khushi)))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/swaps/" + requestId + "/accept").header("Authorization", bearer(priti)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // rooms flipped: Khushi had A-101, Priti had A-102
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(khushi)))
                .andExpect(jsonPath("$.room.roomNumber").value("102"));
        mvc.perform(get("/api/auth/me").header("Authorization", bearer(priti)))
                .andExpect(jsonPath("$.room.roomNumber").value("101"));

        // and it's gone from Priti's pending list
        mvc.perform(get("/api/swaps/incoming").header("Authorization", bearer(priti)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void cantSendARequestBackIfTheyAlreadyAskedYou() throws Exception {
        JsonNode khushi = login("khushi@iiitb.ac.in");
        JsonNode priti = login("priti@iiitb.ac.in");
        long khushiId = khushi.get("student").get("id").asLong();
        long pritiId = priti.get("student").get("id").asLong();

        mvc.perform(post("/api/swaps").header("Authorization", bearer(khushi))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":" + pritiId + "}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/swaps").header("Authorization", bearer(priti))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":" + khushiId + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").exists());
    }
}
