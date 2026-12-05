package com.esd.roomswap.security;

import com.esd.roomswap.entity.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Our simple gatekeeper. No token or a bad token means a 401.
 *
 * Then it checks the role: /api/warden/** is warden-only, and everything else is for
 * students. Getting the wrong one is a 403. This is checked here on the server, so hiding
 * the warden page in the React app isn't the only thing stopping a student.
 *
 * With a good token we stash the caller's id on the request, so controllers know who is
 * calling and nobody can act on someone else's behalf.
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String STUDENT_ID_ATTR = "studentId";
    public static final String WARDEN_ID_ATTR = "wardenId";

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) return true; // let the browser's CORS preflight through, it never has a token

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing token");
            return false;
        }

        JwtUtil.TokenUser user;
        try {
            user = jwtUtil.parse(header.substring(7));
        } catch (Exception e) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
            return false;
        }

        boolean wardenArea = request.getRequestURI().startsWith("/api/warden");
        Role needed = wardenArea ? Role.WARDEN : Role.STUDENT;
        if (user.role() != needed) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN,
                    wardenArea ? "Only the warden can see this" : "This part is for students");
            return false;
        }

        request.setAttribute(wardenArea ? WARDEN_ID_ATTR : STUDENT_ID_ATTR, user.id());
        return true;
    }
}
