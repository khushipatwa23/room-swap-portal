package com.esd.roomswap.service;

import com.esd.roomswap.dto.CreateSwapRequest;
import com.esd.roomswap.dto.StudentDto;
import com.esd.roomswap.dto.SwapRequestDto;
import com.esd.roomswap.entity.Room;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapRequest;
import com.esd.roomswap.entity.SwapStatus;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SwapService {

    private final StudentRepository studentRepository;
    private final SwapRequestRepository swapRepository;

    private Student student(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    private SwapRequest request(Long id) {
        return swapRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Swap request not found"));
    }

    /** Other students who have a room, i.e. who the logged-in student can ask to swap with. */
    @Transactional(readOnly = true)
    public List<StudentDto> swappableStudents(Long me) {
        return studentRepository.findAll().stream()
                .filter(s -> !s.getId().equals(me) && s.getRoom() != null)
                .map(StudentDto::from)
                .toList();
    }

    @Transactional
    public SwapRequestDto create(Long requesterId, CreateSwapRequest body) {
        Student requester = student(requesterId);
        Student recipient = student(body.recipientId());

        if (requester.getId().equals(recipient.getId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot swap with yourself");
        if (requester.getRoom() == null)
            throw new ApiException(HttpStatus.BAD_REQUEST, "You do not have a room allotted");
        if (recipient.getRoom() == null)
            throw new ApiException(HttpStatus.BAD_REQUEST, "That student does not have a room allotted");
        if (swapRepository.existsByRequesterAndRecipientAndStatus(requester, recipient, SwapStatus.PENDING))
            throw new ApiException(HttpStatus.CONFLICT, "You already have a pending request to this student");

        SwapRequest r = SwapRequest.builder()
                .requester(requester).recipient(recipient)
                .requesterRoom(requester.getRoom()).recipientRoom(recipient.getRoom())
                .status(SwapStatus.PENDING).message(body.message())
                .build();
        return SwapRequestDto.from(swapRepository.save(r));
    }

    @Transactional(readOnly = true)
    public List<SwapRequestDto> incoming(Long me, boolean pendingOnly) {
        Student s = student(me);
        var list = pendingOnly
                ? swapRepository.findByRecipientAndStatusOrderByCreatedAtDesc(s, SwapStatus.PENDING)
                : swapRepository.findByRecipientOrderByCreatedAtDesc(s);
        return list.stream().map(SwapRequestDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<SwapRequestDto> outgoing(Long me) {
        return swapRepository.findByRequesterOrderByCreatedAtDesc(student(me)).stream()
                .map(SwapRequestDto::from).toList();
    }

    /**
     * Accept: swap the two students' rooms and cascade, all in one transaction.
     * Cascade = every other pending request involving either student is cancelled,
     * because the room it was made for no longer belongs to that student.
     */
    // noRollbackFor: so the stale-request CANCELLED status below is saved; all checks run before any room changes.
    @Transactional(noRollbackFor = ApiException.class)
    public SwapRequestDto accept(Long me, Long requestId) {
        SwapRequest r = pendingFor(me, requestId);
        Student requester = r.getRequester();
        Student recipient = r.getRecipient();

        // Rooms may have changed since the request was made (e.g. reallocated by the estate office).
        if (!sameRoom(requester.getRoom(), r.getRequesterRoom()) || !sameRoom(recipient.getRoom(), r.getRecipientRoom())) {
            r.setStatus(SwapStatus.CANCELLED);
            r.setRespondedAt(LocalDateTime.now());
            throw new ApiException(HttpStatus.CONFLICT, "Rooms changed since this request was made; it has been cancelled");
        }

        Room a = requester.getRoom();
        Room b = recipient.getRoom();
        // students.room_id is unique, so free one room first, flush, then reassign both.
        requester.setRoom(null);
        studentRepository.saveAndFlush(requester);
        recipient.setRoom(a);
        studentRepository.saveAndFlush(recipient);
        requester.setRoom(b);
        studentRepository.saveAndFlush(requester);

        LocalDateTime now = LocalDateTime.now();
        r.setStatus(SwapStatus.ACCEPTED);
        r.setRespondedAt(now);

        for (SwapRequest other : swapRepository.findPendingInvolving(requester, recipient)) {
            if (other.getId().equals(r.getId())) continue;
            other.setStatus(SwapStatus.CANCELLED);
            other.setRespondedAt(now);
        }
        return SwapRequestDto.from(r);
    }

    @Transactional
    public SwapRequestDto reject(Long me, Long requestId) {
        SwapRequest r = pendingFor(me, requestId);
        r.setStatus(SwapStatus.REJECTED);
        r.setRespondedAt(LocalDateTime.now());
        return SwapRequestDto.from(r);
    }

    /** The requester can withdraw their own pending request. */
    @Transactional
    public SwapRequestDto cancel(Long me, Long requestId) {
        SwapRequest r = request(requestId);
        if (!r.getRequester().getId().equals(me))
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the requester can withdraw this request");
        if (r.getStatus() != SwapStatus.PENDING)
            throw new ApiException(HttpStatus.CONFLICT, "Request is already " + r.getStatus());
        r.setStatus(SwapStatus.CANCELLED);
        r.setRespondedAt(LocalDateTime.now());
        return SwapRequestDto.from(r);
    }

    private SwapRequest pendingFor(Long me, Long requestId) {
        SwapRequest r = request(requestId);
        if (!r.getRecipient().getId().equals(me))
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the recipient can respond to this request");
        if (r.getStatus() != SwapStatus.PENDING)
            throw new ApiException(HttpStatus.CONFLICT, "Request is already " + r.getStatus());
        return r;
    }

    private static boolean sameRoom(Room x, Room y) {
        return x != null && y != null && x.getId().equals(y.getId());
    }
}
