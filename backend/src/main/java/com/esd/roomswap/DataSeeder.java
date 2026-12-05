package com.esd.roomswap;

import com.esd.roomswap.entity.Room;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.repository.RoomRepository;
import com.esd.roomswap.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Fills an empty DB with our four team members and their rooms so we have
 * someone to log in as during the demo. Everyone's password is just "password".
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final RoomRepository roomRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (studentRepository.count() > 0) return;

        String[][] students = {
                {"MT2026043", "Khushi", null, "khushi@iiitb.ac.in", "A", "101", "1"},
                {"MT2026075", "Priti", null, "priti@iiitb.ac.in", "A", "102", "1"},
                {"MT2026110", "Suchi", null, "suchi@iiitb.ac.in", "B", "201", "2"},
                {"MT2026120", "Nitya", "Shree", "nityashree@iiitb.ac.in", "B", "202", "2"},
        };
        String hash = passwordEncoder.encode("password");
        for (String[] s : students) {
            Room room = roomRepository.save(Room.builder()
                    .hostelBlock(s[4]).roomNumber(s[5]).floor(Integer.parseInt(s[6])).build());
            studentRepository.save(Student.builder()
                    .rollNumber(s[0]).firstName(s[1]).lastName(s[2]).email(s[3])
                    .password(hash).room(room).build());
        }
    }
}
