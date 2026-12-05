package com.esd.roomswap.dto;

import com.esd.roomswap.entity.Student;

public record StudentDto(Long id, String rollNumber, String firstName, String lastName, String email, RoomDto room) {
    public static StudentDto from(Student s) {
        return new StudentDto(s.getId(), s.getRollNumber(), s.getFirstName(), s.getLastName(),
                s.getEmail(), RoomDto.from(s.getRoom()));
    }
}
