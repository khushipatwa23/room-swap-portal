package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapRequest;
import com.esd.roomswap.entity.SwapStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SwapRequestRepository extends JpaRepository<SwapRequest, Long> {
    /** Incoming requests shown to a student on login. */
    List<SwapRequest> findByRecipientAndStatusOrderByCreatedAtDesc(Student recipient, SwapStatus status);

    List<SwapRequest> findByRequesterOrderByCreatedAtDesc(Student requester);

    boolean existsByRequesterAndRecipientAndStatus(Student requester, Student recipient, SwapStatus status);
}
