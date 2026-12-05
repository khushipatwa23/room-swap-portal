package com.esd.roomswap.dto;

import com.esd.roomswap.entity.Employee;

public record EmployeeDto(Long id, String name, String email, String title, String department) {
    public static EmployeeDto from(Employee e) {
        return new EmployeeDto(e.getId(), e.fullName(), e.getEmail(), e.getTitle(),
                e.getDepartment() == null ? null : e.getDepartment().getName());
    }
}
