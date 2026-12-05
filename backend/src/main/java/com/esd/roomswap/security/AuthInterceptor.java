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
 * Then it checks the role: /api/warden/** needs ADMIN (the warden), and everything else
 * needs USER (a student). Getting the wrong one is a 403. This is checked here on the server, so hiding
 * the warden page in the React app isn't the only thing stopping a student.
 *
 * With a good token we stash the caller's id on the request, so controllers know who is
 * calling and nobody can act on someone else's behalf.
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String STUDENT_ID_ATTR = "studentId";
    public static final String ADMIN_ID_ATTR = "employeeId";

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) return true; // let the browser's CORS preflight through, it never has a token

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Please log in first");
            return false;
        }

        JwtUtil.TokenUser user;
        try {
            user = jwtUtil.parse(header.substring(7));
        } catch (Exception e) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Your session has expired, please log in again");
            return false;
        }

        boolean wardenArea = request.getRequestURI().startsWith("/api/warden");
        Role needed = wardenArea ? Role.ADMIN : Role.USER;
        if (user.role() != needed) {
            reject(response, HttpServletResponse.SC_FORBIDDEN,
                    wardenArea ? "Only the warden can see this" : "This part is for students");
            return false;
        }

        request.setAttribute(wardenArea ? ADMIN_ID_ATTR : STUDENT_ID_ATTR, user.id());
        return true;
    }

    /** Same {"error": "..."} shape as GlobalExceptionHandler, so the frontend can show it as is. */
    private static void reject(HttpServletResponse response, int status, String message) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"" + message + "\"}");
    }
}
