package com.esd.roomswap.controller;

import com.esd.roomswap.dto.GoogleLoginRequest;
import com.esd.roomswap.dto.LoginResponse;
import com.esd.roomswap.dto.StudentDto;
import com.esd.roomswap.security.AuthInterceptor;
import com.esd.roomswap.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** The login page posts the Google ID token here and gets our own JWT back. */
    @PostMapping("/google")
    public LoginResponse googleLogin(@Valid @RequestBody GoogleLoginRequest req) {
        return authService.googleLogin(req.credential());
    }

    /** Who am I, and which room am I in? The dashboard calls this on load. */
    @GetMapping("/me")
    public StudentDto me(@RequestAttribute(AuthInterceptor.STUDENT_ID_ATTR) Long studentId) {
        return authService.me(studentId);
    }
}
