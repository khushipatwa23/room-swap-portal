package com.esd.roomswap;

import com.esd.roomswap.repository.StudentRepository;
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
 * Khushi asks Priti, Priti sees it, accepts, rooms flip.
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

    @Autowired Tokens tokens;
    @Autowired StudentRepository students;

    private long idOf(String email) {
        return students.findByEmail(email).orElseThrow().getId();
    }

    @Test
    void khushiAsksPritiAndPritiAccepts() throws Exception {
        String khushi = tokens.student("khushi@iiitb.ac.in");
        String priti = tokens.student("priti@iiitb.ac.in");
        long pritiId = idOf("priti@iiitb.ac.in");

        String created = mvc.perform(post("/api/swaps").header("Authorization", khushi)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":" + pritiId + ",\"applicantMessage\":\"want the corner room?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        long requestId = json.readTree(created).get("id").asLong();

        // Priti opens her dashboard and should see it waiting
        mvc.perform(get("/api/swaps/incoming").header("Authorization", priti))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].applicant.name").value("Khushi"))
                .andExpect(jsonPath("$[0].applicantMessage").value("want the corner room?"));

        // Khushi can't accept her own request
        mvc.perform(post("/api/swaps/" + requestId + "/accept").header("Authorization", khushi))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/swaps/" + requestId + "/accept").header("Authorization", priti))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // rooms flipped: Khushi had A-101, Priti had A-102
        mvc.perform(get("/api/auth/me").header("Authorization", khushi))
                .andExpect(jsonPath("$.room.roomNumber").value("102"));
        mvc.perform(get("/api/auth/me").header("Authorization", priti))
                .andExpect(jsonPath("$.room.roomNumber").value("101"));

        // and it's gone from Priti's pending list
        mvc.perform(get("/api/swaps/incoming").header("Authorization", priti))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void cantSendARequestBackIfTheyAlreadyAskedYou() throws Exception {
        String khushi = tokens.student("khushi@iiitb.ac.in");
        String priti = tokens.student("priti@iiitb.ac.in");
        long khushiId = idOf("khushi@iiitb.ac.in");
        long pritiId = idOf("priti@iiitb.ac.in");

        mvc.perform(post("/api/swaps").header("Authorization", khushi)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":" + pritiId + "}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/swaps").header("Authorization", priti)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":" + khushiId + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").exists());
    }
}
