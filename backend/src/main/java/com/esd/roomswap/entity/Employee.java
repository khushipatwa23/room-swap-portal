package com.esd.roomswap.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Employees table from the class diagram. The hostel warden is an employee of the Estate
 * department (the same people use-case 7.1 calls "employee of estate"), and that's what
 * makes them our Admin.
 */
@Entity
@Table(name = "employees")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "employee_id")
    private Long id;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    /** Their Google account. */
    @Column(nullable = false, unique = true)
    private String email;

    private String title;

    @Column(name = "photograph_path")
    private String photographPath;

    @ManyToOne
    @JoinColumn(name = "department")
    private Department department;

    public String fullName() {
        return lastName == null || lastName.isBlank() ? firstName : firstName + " " + lastName;
    }

    public boolean isEstateStaff() {
        return department != null && Department.ESTATE.equalsIgnoreCase(department.getName());
    }
}
