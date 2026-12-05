package com.esd.roomswap;

import com.esd.roomswap.entity.Room;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.repository.RoomRepository;
import com.esd.roomswap.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Seeds a few rooms and students (password "password") on an empty database, for local demos. */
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
                {"IMT2021001", "Aarav", "Sharma", "aarav@iiitb.ac.in", "A", "101", "1"},
                {"IMT2021002", "Diya", "Patel", "diya@iiitb.ac.in", "A", "102", "1"},
                {"MT2024003", "Rohan", "Iyer", "rohan@iiitb.ac.in", "B", "201", "2"},
                {"MT2024004", "Sneha", "Reddy", "sneha@iiitb.ac.in", "B", "202", "2"},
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
