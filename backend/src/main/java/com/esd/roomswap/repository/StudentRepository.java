package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByEmail(String email);
    Optional<Student> findByEmailIgnoreCase(String email);
    Optional<Student> findByRollNumber(String rollNumber);
}
