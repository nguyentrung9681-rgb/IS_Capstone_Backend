package com.iscapstone.backend.repository;

import com.iscapstone.backend.entity.DeliveryOrder;
import com.iscapstone.backend.entity.OrderStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryOrderRepository extends JpaRepository<DeliveryOrder, UUID> {
    List<DeliveryOrder> findAllByOrderByCreatedAtDesc();
    long countByStatus(OrderStatus status);
    boolean existsByOrderCode(String orderCode);
}
