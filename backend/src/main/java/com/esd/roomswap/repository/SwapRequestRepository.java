package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapRequest;
import com.esd.roomswap.entity.SwapStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SwapRequestRepository extends JpaRepository<SwapRequest, Long> {
    /** Shown on the dashboard right after login: requests waiting for my answer. */
    List<SwapRequest> findByRecipientAndStatusOrderByCreatedAtDesc(Student recipient, SwapStatus status);

    List<SwapRequest> findByRecipientOrderByCreatedAtDesc(Student recipient);

    List<SwapRequest> findByRequesterOrderByCreatedAtDesc(Student requester);

    boolean existsByRequesterAndRecipientAndStatus(Student requester, Student recipient, SwapStatus status);

    /**
     * Every pending request where a or b shows up on either side.
     * After a swap goes through, these are stale, so we cancel them.
     */
    @Query("""
            select r from SwapRequest r
            where r.status = com.esd.roomswap.entity.SwapStatus.PENDING
              and (r.requester in (:a, :b) or r.recipient in (:a, :b))
            """)
    List<SwapRequest> findPendingInvolving(@Param("a") Student a, @Param("b") Student b);

    /** Everything that's been decided one way or another and involves me, newest first. */
    @Query("""
            select r from SwapRequest r
            where r.status <> com.esd.roomswap.entity.SwapStatus.PENDING
              and (r.requester = :s or r.recipient = :s)
            order by coalesce(r.respondedAt, r.createdAt) desc
            """)
    List<SwapRequest> findHistoryFor(@Param("s") Student s);

    /** Used by the seeder to clear out old demo students along with their requests. */
    @Modifying
    @Query("delete from SwapRequest r where r.requester = :s or r.recipient = :s")
    void deleteAllInvolving(@Param("s") Student s);
}
