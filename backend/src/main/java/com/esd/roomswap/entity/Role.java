package com.esd.roomswap.entity;

/**
 * The two roles the course asks for. ADMIN is the hostel warden, USER is a normal student.
 * It goes into our JWT so the backend can tell them apart on every request.
 */
public enum Role {
    ADMIN,
    USER
}
