package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** One student asking another: "want to swap rooms?" */
@Entity
@Table(name = "swap_requests")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SwapRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "requester_id")
    private Student requester;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient_id")
    private Student recipient;

    /**
     * We save both rooms as they were when the request was made. Otherwise, after the
     * swap, the history would show the rooms the wrong way round.
     */
    @ManyToOne(optional = false)
    @JoinColumn(name = "requester_room_id")
    private Room requesterRoom;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient_room_id")
    private Room recipientRoom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SwapStatus status;

    @Column(length = 500)
    private String message;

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
