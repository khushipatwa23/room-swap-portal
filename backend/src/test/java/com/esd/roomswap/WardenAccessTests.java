package com.esd.roomswap;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The warden pages must be warden-only, and the warden shouldn't be able to act like a student either. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:wardentest;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class WardenAccessTests {

    @Autowired MockMvc mvc;

    @Autowired Tokens tokens;

    @Test
    void adminSeesEveryRoom() throws Exception {
        mvc.perform(get("/api/warden/rooms").header("Authorization", tokens.warden()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].room.roomNumber").value("101"))
                .andExpect(jsonPath("$[0].occupant.name").value("Khushi"));
    }

    @Test
    void studentsAreKeptOutOfTheWardenView() throws Exception {
        String khushi = tokens.student("khushi@iiitb.ac.in");
        mvc.perform(get("/api/warden/rooms").header("Authorization", khushi)).andExpect(status().isForbidden());
        mvc.perform(get("/api/warden/swaps").header("Authorization", khushi)).andExpect(status().isForbidden());
    }

    @Test
    void noTokenMeansNoWardenViewEither() throws Exception {
        mvc.perform(get("/api/warden/rooms")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCantUseStudentEndpoints() throws Exception {
        String warden = tokens.warden();
        mvc.perform(get("/api/swaps/incoming").header("Authorization", warden)).andExpect(status().isForbidden());
        mvc.perform(post("/api/swaps").header("Authorization", warden)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"recipientId\":1}"))
                .andExpect(status().isForbidden());
    }
}
