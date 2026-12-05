package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Swap_Application table from the class diagram: an applicant asking a recipient to exchange rooms.
 *
 * On top of the diagram's columns (applicant, recipient, applicant_message, status,
 * recipient_message) we keep four more, because the feature needs them:
 *  - applicant_hostel_id / recipient_hostel_id: both rooms as they were when the application was made.
 *    Used to refuse a swap if someone's room changed in between, and so history reads correctly later.
 *  - created_at / responded_at: for sorting and for the "Past requests" dates.
 */
@Entity
@Table(name = "swap_application")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SwapApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "applicant")
    private Student applicant;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient")
    private Student recipient;

    @Column(name = "applicant_message", length = 500)
    private String applicantMessage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SwapStatus status;

    /** Optional reply when the recipient accepts or rejects. */
    @Column(name = "recipient_message", length = 500)
    private String recipientMessage;

    @ManyToOne(optional = false)
    @JoinColumn(name = "applicant_hostel_id")
    private Hostel applicantRoom;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient_hostel_id")
    private Hostel recipientRoom;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
        if (status == null) status = SwapStatus.PENDING;
    }
}
