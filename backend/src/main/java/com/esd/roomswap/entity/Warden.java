package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

/** The hostel warden. Kept in its own table since a warden isn't a student and has no room. */
@Entity
@Table(name = "wardens")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Warden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    /** BCrypt hash, same as students. */
    @Column(nullable = false)
    private String password;
}
