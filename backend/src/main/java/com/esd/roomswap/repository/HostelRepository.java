package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Hostel;
import com.esd.roomswap.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HostelRepository extends JpaRepository<Hostel, Long> {
    /** The room a student is in right now, if any. */
    Optional<Hostel> findByStudent(Student student);

    /** Rooms that have someone in them, i.e. people you could swap with. */
    List<Hostel> findByStudentIsNotNull();
}
