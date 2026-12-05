package com.esd.roomswap.controller;

import com.esd.roomswap.dto.CreateSwapRequest;
import com.esd.roomswap.dto.StudentDto;
import com.esd.roomswap.dto.RespondRequest;
import com.esd.roomswap.dto.SwapApplicationDto;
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
    public SwapApplicationDto create(@RequestAttribute(STUDENT_ID_ATTR) Long me,
                                 @Valid @RequestBody CreateSwapRequest body) {
        return swapService.create(me, body);
    }

    /** Requests other people sent me. Only pending ones unless you tick "show past requests". */
    @GetMapping("/swaps/incoming")
    public List<SwapApplicationDto> incoming(@RequestAttribute(STUDENT_ID_ATTR) Long me,
                                         @RequestParam(defaultValue = "true") boolean pendingOnly) {
        return swapService.incoming(me, pendingOnly);
    }

    @GetMapping("/swaps/outgoing")
    public List<SwapApplicationDto> outgoing(@RequestAttribute(STUDENT_ID_ATTR) Long me) {
        return swapService.outgoing(me);
    }

    @GetMapping("/swaps/history")
    public List<SwapApplicationDto> history(@RequestAttribute(STUDENT_ID_ATTR) Long me) {
        return swapService.history(me);
    }

    @PostMapping("/swaps/{id}/accept")
    public SwapApplicationDto accept(@RequestAttribute(STUDENT_ID_ATTR) Long me, @PathVariable Long id,
                                     @Valid @RequestBody(required = false) RespondRequest body) {
        return swapService.accept(me, id, body == null ? null : body.recipientMessage());
    }

    @PostMapping("/swaps/{id}/reject")
    public SwapApplicationDto reject(@RequestAttribute(STUDENT_ID_ATTR) Long me, @PathVariable Long id,
                                     @Valid @RequestBody(required = false) RespondRequest body) {
        return swapService.reject(me, id, body == null ? null : body.recipientMessage());
    }

    @PostMapping("/swaps/{id}/cancel")
    public SwapApplicationDto cancel(@RequestAttribute(STUDENT_ID_ATTR) Long me, @PathVariable Long id) {
        return swapService.cancel(me, id);
    }
}
