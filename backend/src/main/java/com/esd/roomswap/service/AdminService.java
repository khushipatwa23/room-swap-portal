package com.esd.roomswap.service;

import com.esd.roomswap.dto.EmployeeDto;
import com.esd.roomswap.dto.RoomDto;
import com.esd.roomswap.dto.RoomOccupancyDto;
import com.esd.roomswap.dto.StudentSummary;
import com.esd.roomswap.dto.SwapApplicationDto;
import com.esd.roomswap.entity.Hostel;
import com.esd.roomswap.exception.ApiException;
import com.esd.roomswap.repository.EmployeeRepository;
import com.esd.roomswap.repository.HostelRepository;
import com.esd.roomswap.repository.SwapApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/** What the warden (Admin) can see. Read-only on purpose: the warden watches, students decide. */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final EmployeeRepository employeeRepository;
    private final HostelRepository hostelRepository;
    private final SwapApplicationRepository swapRepository;

    public EmployeeDto me(Long employeeId) {
        return employeeRepository.findById(employeeId).map(EmployeeDto::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
    }

    /** Every room, sorted by hostel then room number, with whoever lives there (if anyone). */
    @Transactional(readOnly = true)
    public List<RoomOccupancyDto> rooms() {
        return hostelRepository.findAll().stream()
                .sorted(Comparator.comparing(Hostel::getName).thenComparing(Hostel::getRoomNumber))
                .map(h -> new RoomOccupancyDto(RoomDto.from(h), StudentSummary.from(h.getStudent())))
                .toList();
    }

    /** All swap applications in the hostel, newest first, so the warden can keep track. */
    @Transactional(readOnly = true)
    public List<SwapApplicationDto> allSwaps() {
        return swapRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(SwapApplicationDto::from).toList();
    }
}
