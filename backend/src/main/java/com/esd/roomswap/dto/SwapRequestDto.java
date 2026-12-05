package com.esd.roomswap.dto;

import com.esd.roomswap.entity.SwapRequest;
import com.esd.roomswap.entity.SwapStatus;

import java.time.LocalDateTime;

public record SwapRequestDto(Long id, StudentSummary requester, StudentSummary recipient,
                             RoomDto requesterRoom, RoomDto recipientRoom, SwapStatus status,
                             String message, LocalDateTime createdAt, LocalDateTime respondedAt) {

    public record StudentSummary(Long id, String rollNumber, String name) {
    }

    private static StudentSummary summary(com.esd.roomswap.entity.Student s) {
        String name = s.getLastName() == null ? s.getFirstName() : s.getFirstName() + " " + s.getLastName();
        return new StudentSummary(s.getId(), s.getRollNumber(), name);
    }

    public static SwapRequestDto from(SwapRequest r) {
        return new SwapRequestDto(r.getId(), summary(r.getRequester()), summary(r.getRecipient()),
                RoomDto.from(r.getRequesterRoom()), RoomDto.from(r.getRecipientRoom()), r.getStatus(),
                r.getMessage(), r.getCreatedAt(), r.getRespondedAt());
    }
}
