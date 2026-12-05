package com.esd.roomswap.dto;

import com.esd.roomswap.entity.Role;

/** student is filled in for a student login, warden for a warden login. The other one is null. */
public record LoginResponse(String token, Role role, StudentDto student, WardenDto warden) {
}
