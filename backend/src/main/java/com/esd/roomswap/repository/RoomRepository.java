package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByHostelBlockAndRoomNumber(String hostelBlock, String roomNumber);
}
