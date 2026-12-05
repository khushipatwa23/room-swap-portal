package com.esd.roomswap.entity;

public enum SwapStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    /** Either the requester took it back, or another swap made it pointless. */
    CANCELLED
}
