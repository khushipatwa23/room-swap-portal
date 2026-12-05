package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "students")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "roll_number", nullable = false, unique = true)
    private String rollNumber;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    /** BCrypt hash, never the plain password. */
    @Column(nullable = false)
    private String password;

    /** Where the student stays right now. One student per room, which is why it's unique. */
    @OneToOne
    @JoinColumn(name = "room_id", unique = true)
    private Room room;
}
