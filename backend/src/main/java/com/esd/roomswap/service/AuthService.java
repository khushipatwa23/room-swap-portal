package com.esd.roomswap.service;

import com.esd.roomswap.dto.LoginRequest;
import com.esd.roomswap.dto.LoginResponse;
import com.esd.roomswap.dto.StudentDto;
import com.esd.roomswap.dto.WardenDto;
import com.esd.roomswap.entity.Role;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.WardenRepository;
import com.esd.roomswap.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final StudentRepository studentRepository;
    private final WardenRepository wardenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    /** One login form for everyone: we check students first, then the warden table. */
    public LoginResponse login(LoginRequest req) {
        var student = studentRepository.findByEmail(req.email())
                .filter(s -> passwordEncoder.matches(req.password(), s.getPassword()));
        if (student.isPresent()) {
            var s = student.get();
            return new LoginResponse(jwtUtil.generateToken(s.getId(), Role.STUDENT), Role.STUDENT, StudentDto.from(s), null);
        }

        var warden = wardenRepository.findByEmail(req.email())
                .filter(w -> passwordEncoder.matches(req.password(), w.getPassword()));
        if (warden.isPresent()) {
            var w = warden.get();
            return new LoginResponse(jwtUtil.generateToken(w.getId(), Role.WARDEN), Role.WARDEN, null, WardenDto.from(w));
        }

        throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    public StudentDto me(Long studentId) {
        return studentRepository.findById(studentId)
                .map(StudentDto::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }
}
