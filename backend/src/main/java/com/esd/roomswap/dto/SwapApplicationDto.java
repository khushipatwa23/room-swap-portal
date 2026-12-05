package com.esd.roomswap.dto;

import com.esd.roomswap.entity.SwapApplication;
import com.esd.roomswap.entity.SwapStatus;

import java.time.LocalDateTime;

public record SwapApplicationDto(Long id, StudentSummary applicant, StudentSummary recipient,
                                 RoomDto applicantRoom, RoomDto recipientRoom, SwapStatus status,
                                 String applicantMessage, String recipientMessage,
                                 LocalDateTime createdAt, LocalDateTime respondedAt) {

    public static SwapApplicationDto from(SwapApplication a) {
        return new SwapApplicationDto(a.getId(), StudentSummary.from(a.getApplicant()), StudentSummary.from(a.getRecipient()),
                RoomDto.from(a.getApplicantRoom()), RoomDto.from(a.getRecipientRoom()), a.getStatus(),
                a.getApplicantMessage(), a.getRecipientMessage(), a.getCreatedAt(), a.getRespondedAt());
    }
}
