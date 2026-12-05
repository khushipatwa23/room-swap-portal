package com.esd.roomswap.dto;

/** One row of the warden's room list. occupant is null when the room is empty. */
public record RoomOccupancyDto(RoomDto room, SwapRequestDto.StudentSummary occupant) {
}
