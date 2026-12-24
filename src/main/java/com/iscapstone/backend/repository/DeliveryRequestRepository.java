package com.iscapstone.backend.repository;

import com.iscapstone.backend.entity.DeliveryRequest;
import com.iscapstone.backend.entity.RequestStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRequestRepository extends JpaRepository<DeliveryRequest, UUID> {
    List<DeliveryRequest> findAllByOrderByCreatedAtDesc();
    List<DeliveryRequest> findByStatusOrderByCreatedAtDesc(RequestStatus status);
    List<DeliveryRequest> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<DeliveryRequest> findByCustomerIdAndStatusOrderByCreatedAtDesc(UUID customerId, RequestStatus status);
    Optional<DeliveryRequest> findByIdAndCustomerId(UUID id, UUID customerId);
    long countByStatus(RequestStatus status);
    boolean existsByRequestCode(String requestCode);
}
