package com.esd.roomswap.entity;

public enum SwapStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    /** Withdrawn by the requester, or auto-cancelled because a room changed. */
    CANCELLED
}
