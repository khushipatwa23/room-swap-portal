package com.esd.roomswap;

import com.esd.roomswap.entity.Room;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.repository.RoomRepository;
import com.esd.roomswap.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.assertThat;

/** Simulates a database that still has the old placeholder students in it. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:seedtest;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DataSeederTests {

    @Autowired DataSeeder seeder;
    @Autowired StudentRepository students;
    @Autowired RoomRepository rooms;
    @Autowired PasswordEncoder encoder;

    @Test
    void oldDemoStudentsGetReplacedByTheTeam() throws Exception {
        // wipe what the seeder did on startup and put an "old" database back
        students.deleteAll();
        Room a101 = rooms.findByHostelBlockAndRoomNumber("A", "101").orElseThrow();
        students.save(Student.builder().rollNumber("IMT2021001").firstName("Aarav").lastName("Sharma")
                .email("aarav@iiitb.ac.in").password(encoder.encode("password")).room(a101).build());

        seeder.run();

        assertThat(students.findByEmail("aarav@iiitb.ac.in")).isEmpty();
        Student khushi = students.findByEmail("khushi@iiitb.ac.in").orElseThrow();
        assertThat(encoder.matches("password", khushi.getPassword())).isTrue();
        assertThat(khushi.getRoom().getRoomNumber()).isEqualTo("101");
        assertThat(students.count()).isEqualTo(4);
    }
}
