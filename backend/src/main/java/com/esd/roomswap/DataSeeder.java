package com.esd.roomswap;

import com.esd.roomswap.entity.Room;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.Warden;
import com.esd.roomswap.repository.RoomRepository;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapRequestRepository;
import com.esd.roomswap.repository.WardenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Makes sure our four team members exist (with rooms) every time the app starts,
 * so we always have someone to log in as during the demo. Everyone's password is "password".
 * It also adds the warden account: warden@iiitb.ac.in / warden123.
 *
 * It also throws out the placeholder students from the very first version (Aarav, Diya, ...),
 * in case your database was created back then. That way you don't have to drop the DB by hand.
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final List<String> OLD_DEMO_EMAILS = List.of(
            "aarav@iiitb.ac.in", "diya@iiitb.ac.in", "rohan@iiitb.ac.in", "sneha@iiitb.ac.in");

    private static final String[][] TEAM = {
            // roll, first name, last name, email, block, room, floor
            {"MT2026043", "Khushi", null, "khushi@iiitb.ac.in", "A", "101", "1"},
            {"MT2026075", "Priti", null, "priti@iiitb.ac.in", "A", "102", "1"},
            {"MT2026110", "Suchi", null, "suchi@iiitb.ac.in", "B", "201", "2"},
            {"MT2026120", "Nitya", "Shree", "nityashree@iiitb.ac.in", "B", "202", "2"},
    };

    private final RoomRepository roomRepository;
    private final StudentRepository studentRepository;
    private final SwapRequestRepository swapRepository;
    private final WardenRepository wardenRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        // 1. get rid of the old placeholder students and anything they were part of
        for (String email : OLD_DEMO_EMAILS) {
            studentRepository.findByEmail(email).ifPresent(old -> {
                swapRepository.deleteAllInvolving(old);
                studentRepository.delete(old);
            });
        }
        studentRepository.flush();

        // 2. add any team member who isn't there yet. Existing ones are left alone,
        //    so rooms that were swapped during testing stay swapped.
        String hash = passwordEncoder.encode("password");
        for (String[] t : TEAM) {
            if (studentRepository.findByRollNumber(t[0]).isPresent()) continue;

            Room room = roomRepository.findByHostelBlockAndRoomNumber(t[4], t[5])
                    .orElseGet(() -> roomRepository.save(Room.builder()
                            .hostelBlock(t[4]).roomNumber(t[5]).floor(Integer.parseInt(t[6])).build()));
            boolean roomTaken = studentRepository.findAll().stream()
                    .anyMatch(s -> s.getRoom() != null && s.getRoom().getId().equals(room.getId()));

            studentRepository.save(Student.builder()
                    .rollNumber(t[0]).firstName(t[1]).lastName(t[2]).email(t[3])
                    .password(hash)
                    .room(roomTaken ? null : room)
                    .build());
        }

        // 3. the warden, if we don't have one yet
        if (wardenRepository.findByEmail("warden@iiitb.ac.in").isEmpty()) {
            wardenRepository.save(Warden.builder()
                    .name("Hostel Warden").email("warden@iiitb.ac.in")
                    .password(passwordEncoder.encode("warden123"))
                    .build());
        }
    }
}
