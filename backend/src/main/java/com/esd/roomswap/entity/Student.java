package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Students table from the Academic-ERP class diagram. A student is our Normal User (role USER)
 * and logs in with the Google account in {@code email}.
 *
 * domain, specialisation and placement_id are foreign keys to tables owned by other ERP modules
 * (Domains, Specialisation, Placement). Room swapping never reads them, so they're kept as plain
 * nullable ids here instead of pulling those whole tables into this project.
 */
@Entity
@Table(name = "students")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "student_id")
    private Long id;

    @Column(name = "roll_number", nullable = false, unique = true)
    private String rollNumber;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "photograph_path")
    private String photographPath;

    @Column(precision = 4, scale = 2)
    private BigDecimal cgpa;

    @Column(name = "total_credits")
    private Integer totalCredits;

    @Column(name = "graduation_year")
    private Integer graduationYear;

    @Column(name = "domain")
    private Long domainId;

    @Column(name = "specialisation")
    private Long specialisationId;

    @Column(name = "placement_id")
    private Long placementId;

    /**
     * The hostel room this student is in. The link itself lives on Hostel.student_id (that's how
     * the class diagram draws it), so this side is read-only: mappedBy.
     */
    @OneToOne(mappedBy = "student")
    private Hostel room;

    public String fullName() {
        return lastName == null || lastName.isBlank() ? firstName : firstName + " " + lastName;
    }
}
