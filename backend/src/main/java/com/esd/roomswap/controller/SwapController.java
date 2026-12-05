package com.esd.roomswap.controller;

import com.esd.roomswap.dto.CreateSwapRequest;
import com.esd.roomswap.dto.StudentDto;
import com.esd.roomswap.dto.SwapRequestDto;
import com.esd.roomswap.service.SwapService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.esd.roomswap.security.AuthInterceptor.STUDENT_ID_ATTR;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SwapController {

    private final SwapService swapService;

    @GetMapping("/students")
    public List<StudentDto> students(@RequestAttribute(STUDENT_ID_ATTR) Long me) {
        return swapService.swappableStudents(me);
    }

    @PostMapping("/swaps")
    @ResponseStatus(HttpStatus.CREATED)
    public SwapRequestDto create(@RequestAttribute(STUDENT_ID_ATTR) Long me,
                                 @Valid @RequestBody CreateSwapRequest body) {
        return swapService.create(me, body);
    }

    /** Requests other people sent me. Only pending ones unless you tick "show past requests". */
    @GetMapping("/swaps/incoming")
    public List<SwapRequestDto> incoming(@RequestAttribute(STUDENT_ID_ATTR) Long me,
                                         @RequestParam(defaultValue = "true") boolean pendingOnly) {
        return swapService.incoming(me, pendingOnly);
    }

    @GetMapping("/swaps/outgoing")
    public List<SwapRequestDto> outgoing(@RequestAttribute(STUDENT_ID_ATTR) Long me) {
        return swapService.outgoing(me);
    }

    @GetMapping("/swaps/history")
    public List<SwapRequestDto> history(@RequestAttribute(STUDENT_ID_ATTR) Long me) {
        return swapService.history(me);
    }

    @PostMapping("/swaps/{id}/accept")
    public SwapRequestDto accept(@RequestAttribute(STUDENT_ID_ATTR) Long me, @PathVariable Long id) {
        return swapService.accept(me, id);
    }

    @PostMapping("/swaps/{id}/reject")
    public SwapRequestDto reject(@RequestAttribute(STUDENT_ID_ATTR) Long me, @PathVariable Long id) {
        return swapService.reject(me, id);
    }

    @PostMapping("/swaps/{id}/cancel")
    public SwapRequestDto cancel(@RequestAttribute(STUDENT_ID_ATTR) Long me, @PathVariable Long id) {
        return swapService.cancel(me, id);
    }
}
