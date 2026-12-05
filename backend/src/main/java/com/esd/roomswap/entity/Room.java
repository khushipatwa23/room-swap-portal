package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

/** A hostel room. At most one student lives in it (the link is on the Student side). */
@Entity
@Table(name = "rooms",
       uniqueConstraints = @UniqueConstraint(columnNames = {"hostel_block", "room_number"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hostel_block", nullable = false)
    private String hostelBlock;

    @Column(name = "room_number", nullable = false)
    private String roomNumber;

    @Column(nullable = false)
    private Integer floor;
}
