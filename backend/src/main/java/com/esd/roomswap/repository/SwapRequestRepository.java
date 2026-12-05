package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapRequest;
import com.esd.roomswap.entity.SwapStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SwapRequestRepository extends JpaRepository<SwapRequest, Long> {
    /** Incoming requests shown to a student on login. */
    List<SwapRequest> findByRecipientAndStatusOrderByCreatedAtDesc(Student recipient, SwapStatus status);

    List<SwapRequest> findByRecipientOrderByCreatedAtDesc(Student recipient);

    List<SwapRequest> findByRequesterOrderByCreatedAtDesc(Student requester);

    boolean existsByRequesterAndRecipientAndStatus(Student requester, Student recipient, SwapStatus status);

    /** All pending requests that involve either student, on either side. Used to cascade after a swap. */
    @Query("""
            select r from SwapRequest r
            where r.status = com.esd.roomswap.entity.SwapStatus.PENDING
              and (r.requester in (:a, :b) or r.recipient in (:a, :b))
            """)
    List<SwapRequest> findPendingInvolving(@Param("a") Student a, @Param("b") Student b);
}
