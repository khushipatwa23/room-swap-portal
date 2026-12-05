package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
}
