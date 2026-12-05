package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapApplication;
import com.esd.roomswap.entity.SwapStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SwapApplicationRepository extends JpaRepository<SwapApplication, Long> {
    /** Shown on the dashboard right after login: applications waiting for my answer. */
    List<SwapApplication> findByRecipientAndStatusOrderByCreatedAtDesc(Student recipient, SwapStatus status);

    List<SwapApplication> findByRecipientOrderByCreatedAtDesc(Student recipient);

    List<SwapApplication> findByApplicantOrderByCreatedAtDesc(Student applicant);

    boolean existsByApplicantAndRecipientAndStatus(Student applicant, Student recipient, SwapStatus status);

    /**
     * Every pending application where a or b shows up on either side.
     * After a swap goes through, these are stale, so we cancel them.
     */
    @Query("""
            select a from SwapApplication a
            where a.status = com.esd.roomswap.entity.SwapStatus.PENDING
              and (a.applicant in (:a, :b) or a.recipient in (:a, :b))
            """)
    List<SwapApplication> findPendingInvolving(@Param("a") Student a, @Param("b") Student b);

    /** Everything that's been decided one way or another and involves me, newest first. */
    @Query("""
            select a from SwapApplication a
            where a.status <> com.esd.roomswap.entity.SwapStatus.PENDING
              and (a.applicant = :s or a.recipient = :s)
            order by coalesce(a.respondedAt, a.createdAt) desc
            """)
    List<SwapApplication> findHistoryFor(@Param("s") Student s);
}
