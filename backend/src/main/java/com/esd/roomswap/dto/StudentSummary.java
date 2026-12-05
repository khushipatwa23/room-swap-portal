package com.esd.roomswap.dto;

import com.esd.roomswap.entity.Student;

/** Just enough about a student to show their name in a list. */
public record StudentSummary(Long id, String rollNumber, String name) {
    public static StudentSummary from(Student s) {
        return s == null ? null : new StudentSummary(s.getId(), s.getRollNumber(), s.fullName());
    }
}
