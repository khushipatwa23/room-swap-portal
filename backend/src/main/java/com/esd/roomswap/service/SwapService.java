package com.esd.roomswap.service;

import com.esd.roomswap.dto.CreateSwapRequest;
import com.esd.roomswap.dto.StudentDto;
import com.esd.roomswap.dto.SwapApplicationDto;
import com.esd.roomswap.entity.Hostel;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapApplication;
import com.esd.roomswap.entity.SwapStatus;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.HostelRepository;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SwapService {

    private final StudentRepository studentRepository;
    private final HostelRepository hostelRepository;
    private final SwapApplicationRepository swapRepository;

    private Student student(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }

    private SwapApplication application(Long id) {
        return swapRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Swap request not found"));
    }

    private Hostel roomOf(Student s) {
        return hostelRepository.findByStudent(s).orElse(null);
    }

    /** People you could swap with: everyone except you who actually has a room. */
    @Transactional(readOnly = true)
    public List<StudentDto> swappableStudents(Long me) {
        return hostelRepository.findByStudentIsNotNull().stream()
                .map(Hostel::getStudent)
                .filter(s -> !s.getId().equals(me))
                .sorted(Comparator.comparing(Student::getFirstName))
                .map(StudentDto::from)
                .toList();
    }

    @Transactional
    public SwapApplicationDto create(Long applicantId, CreateSwapRequest body) {
        Student applicant = student(applicantId);
        Student recipient = student(body.recipientId());

        if (applicant.getId().equals(recipient.getId()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot swap with yourself");
        Hostel applicantRoom = roomOf(applicant);
        Hostel recipientRoom = roomOf(recipient);
        if (applicantRoom == null)
            throw new ApiException(HttpStatus.BAD_REQUEST, "You do not have a room allotted");
        if (recipientRoom == null)
            throw new ApiException(HttpStatus.BAD_REQUEST, "That student does not have a room allotted");
        if (swapRepository.existsByApplicantAndRecipientAndStatus(applicant, recipient, SwapStatus.PENDING))
            throw new ApiException(HttpStatus.CONFLICT, "You already have a pending request to this student");
        // if they've already asked *you*, sending one back is pointless, just accept theirs
        if (swapRepository.existsByApplicantAndRecipientAndStatus(recipient, applicant, SwapStatus.PENDING))
            throw new ApiException(HttpStatus.CONFLICT,
                    "This student already sent you a swap request. Accept it from your incoming requests instead");

        SwapApplication a = SwapApplication.builder()
                .applicant(applicant).recipient(recipient)
                .applicantRoom(applicantRoom).recipientRoom(recipientRoom)
                .status(SwapStatus.PENDING).applicantMessage(blankToNull(body.applicantMessage()))
                .build();
        return SwapApplicationDto.from(swapRepository.save(a));
    }

    @Transactional(readOnly = true)
    public List<SwapApplicationDto> incoming(Long me, boolean pendingOnly) {
        Student s = student(me);
        var list = pendingOnly
                ? swapRepository.findByRecipientAndStatusOrderByCreatedAtDesc(s, SwapStatus.PENDING)
                : swapRepository.findByRecipientOrderByCreatedAtDesc(s);
        return list.stream().map(SwapApplicationDto::from).toList();
    }

    @Transactional(readOnly = true)
    public List<SwapApplicationDto> outgoing(Long me) {
        return swapRepository.findByApplicantOrderByCreatedAtDesc(student(me)).stream()
                .map(SwapApplicationDto::from).toList();
    }

    /** Past requests (accepted, rejected, cancelled), whether I sent them or got them. */
    @Transactional(readOnly = true)
    public List<SwapApplicationDto> history(Long me) {
        return swapRepository.findHistoryFor(student(me)).stream().map(SwapApplicationDto::from).toList();
    }

    /**
     * The main part of 7.2. When the recipient says yes we swap the two rooms,
     * and then "cascade": any other pending request involving either of them gets
     * cancelled, since it was asking for a room that person doesn't have anymore.
     * It's all one transaction, so we never end up with half a swap.
     *
     * noRollbackFor is there so that when we cancel a stale request below, the
     * CANCELLED status actually sticks. No rooms have moved at that point, so it's safe.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public SwapApplicationDto accept(Long me, Long applicationId, String recipientMessage) {
        SwapApplication a = pendingFor(me, applicationId);
        Student applicant = a.getApplicant();
        Student recipient = a.getRecipient();
        Hostel roomA = roomOf(applicant);
        Hostel roomB = roomOf(recipient);

        // The estate office (7.1) might have moved someone since the request was sent.
        // If so, the request no longer makes sense, so we cancel it instead of swapping.
        if (!sameRoom(roomA, a.getApplicantRoom()) || !sameRoom(roomB, a.getRecipientRoom())) {
            a.setStatus(SwapStatus.CANCELLED);
            a.setRespondedAt(LocalDateTime.now());
            throw new ApiException(HttpStatus.CONFLICT, "Rooms changed since this request was made; it has been cancelled");
        }

        // hostel.student_id is unique, so a direct A<->B swap trips the constraint halfway.
        // Workaround: empty room A, put the applicant in room B, then put the recipient in room A.
        // Flushing after each step keeps the order the database sees.
        roomA.setStudent(null);
        hostelRepository.saveAndFlush(roomA);
        roomB.setStudent(applicant);
        hostelRepository.saveAndFlush(roomB);
        roomA.setStudent(recipient);
        hostelRepository.saveAndFlush(roomA);

        LocalDateTime now = LocalDateTime.now();
        a.setStatus(SwapStatus.ACCEPTED);
        a.setRecipientMessage(blankToNull(recipientMessage));
        a.setRespondedAt(now);

        for (SwapApplication other : swapRepository.findPendingInvolving(applicant, recipient)) {
            if (other.getId().equals(a.getId())) continue;
            other.setStatus(SwapStatus.CANCELLED);
            other.setRespondedAt(now);
        }
        return SwapApplicationDto.from(a);
    }

    @Transactional
    public SwapApplicationDto reject(Long me, Long applicationId, String recipientMessage) {
        SwapApplication a = pendingFor(me, applicationId);
        a.setStatus(SwapStatus.REJECTED);
        a.setRecipientMessage(blankToNull(recipientMessage));
        a.setRespondedAt(LocalDateTime.now());
        return SwapApplicationDto.from(a);
    }

    /** Changed your mind? You can pull back a request as long as it's still pending. */
    @Transactional
    public SwapApplicationDto cancel(Long me, Long applicationId) {
        SwapApplication a = application(applicationId);
        if (!a.getApplicant().getId().equals(me))
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the requester can withdraw this request");
        if (a.getStatus() != SwapStatus.PENDING)
            throw new ApiException(HttpStatus.CONFLICT, "Request is already " + a.getStatus());
        a.setStatus(SwapStatus.CANCELLED);
        a.setRespondedAt(LocalDateTime.now());
        return SwapApplicationDto.from(a);
    }

    private SwapApplication pendingFor(Long me, Long applicationId) {
        SwapApplication a = application(applicationId);
        if (!a.getRecipient().getId().equals(me))
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the recipient can respond to this request");
        if (a.getStatus() != SwapStatus.PENDING)
            throw new ApiException(HttpStatus.CONFLICT, "Request is already " + a.getStatus());
        return a;
    }

    private static boolean sameRoom(Hostel x, Hostel y) {
        return x != null && y != null && x.getId().equals(y.getId());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
