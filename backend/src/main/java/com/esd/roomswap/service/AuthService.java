package com.esd.roomswap.service;

import com.esd.roomswap.dto.EmployeeDto;
import com.esd.roomswap.dto.LoginResponse;
import com.esd.roomswap.dto.StudentDto;
import com.esd.roomswap.entity.Role;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.EmployeeRepository;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.security.GoogleTokenVerifier;
import com.esd.roomswap.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final StudentRepository studentRepository;
    private final EmployeeRepository employeeRepository;
    private final GoogleTokenVerifier googleTokenVerifier;
    private final JwtUtil jwtUtil;

    /**
     * Google tells us who you are (your email); our database decides what you're allowed to do:
     *  - an employee of the Estate department (the hostel warden) gets ADMIN
     *  - a student gets USER
     *  - anyone else is turned away, even if their Google sign-in was fine.
     */
    @Transactional(readOnly = true)
    public LoginResponse googleLogin(String credential) {
        String email = googleTokenVerifier.verifyAndGetEmail(credential);

        var employee = employeeRepository.findByEmailIgnoreCase(email);
        if (employee.isPresent()) {
            var e = employee.get();
            if (!e.isEstateStaff())
                throw new ApiException(HttpStatus.FORBIDDEN, "Only Estate department staff can use the hostel admin view");
            return new LoginResponse(jwtUtil.generateToken(e.getId(), Role.ADMIN), Role.ADMIN, null, EmployeeDto.from(e));
        }

        var student = studentRepository.findByEmailIgnoreCase(email);
        if (student.isPresent()) {
            var s = student.get();
            return new LoginResponse(jwtUtil.generateToken(s.getId(), Role.USER), Role.USER, StudentDto.from(s), null);
        }

        throw new ApiException(HttpStatus.FORBIDDEN,
                "The Google account " + email + " isn't registered in the hostel portal");
    }

    @Transactional(readOnly = true)
    public StudentDto me(Long studentId) {
        return studentRepository.findById(studentId)
                .map(StudentDto::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }
}
