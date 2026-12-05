package com.esd.roomswap.dto;

import com.esd.roomswap.entity.Hostel;

/** A hostel room as the frontend sees it. hostelName is the block, e.g. "Block A". */
public record RoomDto(Long id, String hostelName, String roomNumber, Integer floor) {
    public static RoomDto from(Hostel h) {
        return h == null ? null : new RoomDto(h.getId(), h.getName(), h.getRoomNumber(), h.getFloor());
    }
}
