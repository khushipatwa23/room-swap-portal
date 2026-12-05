package com.esd.roomswap.repository;

import com.esd.roomswap.entity.Warden;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WardenRepository extends JpaRepository<Warden, Long> {
    Optional<Warden> findByEmail(String email);
}
