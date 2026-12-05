package com.esd.roomswap.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What the frontend sends when you apply for a swap: who with, and an optional note for them. */
public record CreateSwapRequest(@NotNull Long recipientId, @Size(max = 500) String applicantMessage) {
}
