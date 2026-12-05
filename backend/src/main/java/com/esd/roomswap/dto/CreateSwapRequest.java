package com.esd.roomswap.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/swaps: the student to swap with, plus an optional note. */
public record CreateSwapRequest(@NotNull Long recipientId, @Size(max = 500) String message) {
}
