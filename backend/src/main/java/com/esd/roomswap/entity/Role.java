package com.esd.roomswap.entity;

/** Who is logged in. Goes into the JWT so the backend can tell students and the warden apart. */
public enum Role {
    STUDENT,
    WARDEN
}
