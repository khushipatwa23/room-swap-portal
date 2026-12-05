package com.esd.roomswap.controller;

import com.esd.roomswap.dto.RoomOccupancyDto;
import com.esd.roomswap.dto.SwapRequestDto;
import com.esd.roomswap.dto.WardenDto;
import com.esd.roomswap.service.WardenService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.esd.roomswap.security.AuthInterceptor.WARDEN_ID_ATTR;

/** Everything under /api/warden. AuthInterceptor already made sure the caller is the warden. */
@RestController
@RequestMapping("/api/warden")
@RequiredArgsConstructor
public class WardenController {

    private final WardenService wardenService;

    @GetMapping("/me")
    public WardenDto me(@RequestAttribute(WARDEN_ID_ATTR) Long wardenId) {
        return wardenService.me(wardenId);
    }

    @GetMapping("/rooms")
    public List<RoomOccupancyDto> rooms() {
        return wardenService.rooms();
    }

    @GetMapping("/swaps")
    public List<SwapRequestDto> swaps() {
        return wardenService.allSwaps();
    }
}
