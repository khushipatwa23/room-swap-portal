package com.esd.roomswap.dto;

import com.esd.roomswap.entity.Warden;

public record WardenDto(Long id, String name, String email) {
    public static WardenDto from(Warden w) {
        return new WardenDto(w.getId(), w.getName(), w.getEmail());
    }
}
