package com.esd.roomswap.dto;

import com.esd.roomswap.entity.Role;

/** student is filled in for a USER login, admin for an ADMIN login. The other one is null. */
public record LoginResponse(String token, Role role, StudentDto student, EmployeeDto admin) {
}
