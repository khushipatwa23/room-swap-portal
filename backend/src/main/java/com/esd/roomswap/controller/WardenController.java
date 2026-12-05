package com.esd.roomswap.controller;

import com.esd.roomswap.dto.EmployeeDto;
import com.esd.roomswap.dto.RoomOccupancyDto;
import com.esd.roomswap.dto.SwapApplicationDto;
import com.esd.roomswap.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.esd.roomswap.security.AuthInterceptor.ADMIN_ID_ATTR;

/** Everything under /api/warden. AuthInterceptor already made sure the caller has the ADMIN role. */
@RestController
@RequestMapping("/api/warden")
@RequiredArgsConstructor
public class WardenController {

    private final AdminService adminService;

    @GetMapping("/me")
    public EmployeeDto me(@RequestAttribute(ADMIN_ID_ATTR) Long employeeId) {
        return adminService.me(employeeId);
    }

    @GetMapping("/rooms")
    public List<RoomOccupancyDto> rooms() {
        return adminService.rooms();
    }

    @GetMapping("/swaps")
    public List<SwapApplicationDto> swaps() {
        return adminService.allSwaps();
    }
}
