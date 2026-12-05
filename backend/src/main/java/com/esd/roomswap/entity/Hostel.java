package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Hostel table from the class diagram: one row per hostel room, and student_id says who lives
 * there (null = vacant). A swap is just two of these rows exchanging their student_id.
 */
@Entity
@Table(name = "hostel")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Hostel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Hostel block / building name, e.g. "Block A". */
    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer floor;

    @Column(name = "room_number", nullable = false)
    private String roomNumber;

    /** Unique: one student can't hold two rooms. */
    @OneToOne
    @JoinColumn(name = "student_id", unique = true)
    private Student student;
}
