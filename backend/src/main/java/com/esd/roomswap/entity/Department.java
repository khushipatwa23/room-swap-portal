package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

/** Departments table from the class diagram. The "Estate" department runs the hostels. */
@Entity
@Table(name = "departments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Department {

    /** Employees of this department get the ADMIN role in this portal. */
    public static final String ESTATE = "Estate";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "department_id")
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    private Integer capacity;
}
