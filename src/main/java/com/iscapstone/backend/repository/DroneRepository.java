package com.iscapstone.backend.repository;

import com.iscapstone.backend.entity.Drone;
import com.iscapstone.backend.entity.DroneStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DroneRepository extends JpaRepository<Drone, UUID> {
    Optional<Drone> findByCodeIgnoreCase(String code);
    long countByStatus(DroneStatus status);
}
