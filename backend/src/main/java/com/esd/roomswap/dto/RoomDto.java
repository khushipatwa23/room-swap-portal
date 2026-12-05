package com.esd.roomswap.dto;

import com.esd.roomswap.entity.Room;

public record RoomDto(Long id, String hostelBlock, String roomNumber, Integer floor) {
    public static RoomDto from(Room r) {
        return r == null ? null : new RoomDto(r.getId(), r.getHostelBlock(), r.getRoomNumber(), r.getFloor());
    }
}
