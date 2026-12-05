package com.esd.roomswap.service;

import com.esd.roomswap.dto.LoginRequest;
import com.esd.roomswap.dto.LoginResponse;
import com.esd.roomswap.dto.StudentDto;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public LoginResponse login(LoginRequest req) {
        Student s = studentRepository.findByEmail(req.email())
                .filter(st -> passwordEncoder.matches(req.password(), st.getPassword()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return new LoginResponse(jwtUtil.generateToken(s.getId()), StudentDto.from(s));
    }

    public StudentDto me(Long studentId) {
        return studentRepository.findById(studentId)
                .map(StudentDto::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }
}
