package com.esd.roomswap.dto;

import jakarta.validation.constraints.Size;

/** Optional body for accept / reject: a short reply to the applicant. */
public record RespondRequest(@Size(max = 500) String recipientMessage) {
}
