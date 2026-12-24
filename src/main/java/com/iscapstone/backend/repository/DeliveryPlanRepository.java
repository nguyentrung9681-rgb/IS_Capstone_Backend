package com.iscapstone.backend.repository;

import com.iscapstone.backend.entity.DeliveryPlan;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryPlanRepository extends JpaRepository<DeliveryPlan, UUID> {
    List<DeliveryPlan> findAllByOrderByCreatedAtDesc();
    List<DeliveryPlan> findTop5ByOrderByCreatedAtDesc();
}
