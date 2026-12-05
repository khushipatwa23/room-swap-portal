package com.esd.roomswap;

import com.esd.roomswap.entity.Role;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.EmployeeRepository;
import com.esd.roomswap.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Skips the Google step in tests: hands out the same JWT our login would, for a given email. */
@Component
@RequiredArgsConstructor
public class Tokens {

    private final JwtUtil jwt;
    private final StudentRepository students;
    private final EmployeeRepository employees;

    public String student(String email) {
        return "Bearer " + jwt.generateToken(students.findByEmail(email).orElseThrow().getId(), Role.USER);
    }

    public String warden() {
        return "Bearer " + jwt.generateToken(employees.findByEmail("warden@iiitb.ac.in").orElseThrow().getId(), Role.ADMIN);
    }
}
