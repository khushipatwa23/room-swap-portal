package com.esd.roomswap.service;

import com.esd.roomswap.dto.RoomDto;
import com.esd.roomswap.dto.RoomOccupancyDto;
import com.esd.roomswap.dto.SwapRequestDto;
import com.esd.roomswap.dto.WardenDto;
import com.esd.roomswap.entity.Room;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.RoomRepository;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapRequestRepository;
import com.esd.roomswap.repository.WardenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WardenService {

    private final WardenRepository wardenRepository;
    private final RoomRepository roomRepository;
    private final StudentRepository studentRepository;
    private final SwapRequestRepository swapRepository;

    public WardenDto me(Long wardenId) {
        return wardenRepository.findById(wardenId).map(WardenDto::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Warden not found"));
    }

    /** Every room, sorted by block then room number, with whoever lives there (if anyone). */
    @Transactional(readOnly = true)
    public List<RoomOccupancyDto> rooms() {
        Map<Long, Student> byRoom = studentRepository.findAll().stream()
                .filter(s -> s.getRoom() != null)
                .collect(Collectors.toMap(s -> s.getRoom().getId(), Function.identity()));

        return roomRepository.findAll().stream()
                .sorted(Comparator.comparing(Room::getHostelBlock).thenComparing(Room::getRoomNumber))
                .map(r -> {
                    Student s = byRoom.get(r.getId());
                    return new RoomOccupancyDto(RoomDto.from(r), s == null ? null : SwapRequestDto.summary(s));
                })
                .toList();
    }

    /** All swap requests in the hostel, newest first, so the warden can keep track. */
    @Transactional(readOnly = true)
    public List<SwapRequestDto> allSwaps() {
        return swapRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(SwapRequestDto::from).toList();
    }
}
