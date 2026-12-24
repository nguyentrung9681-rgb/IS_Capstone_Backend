package com.iscapstone.backend.service;

import com.iscapstone.backend.dto.customer.CreateDeliveryRequestDto;
import com.iscapstone.backend.dto.customer.DeliveryRequestResponse;
import com.iscapstone.backend.entity.DeliveryRequest;
import com.iscapstone.backend.entity.NotificationType;
import com.iscapstone.backend.entity.RequestStatus;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.DeliveryRequestRepository;
import com.iscapstone.backend.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerRequestService {

    private final DeliveryRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional
    public DeliveryRequestResponse createRequest(UUID customerId, CreateDeliveryRequestDto dto) {
        if (dto.timeWindowStart().compareTo(dto.timeWindowEnd()) >= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIME_WINDOW",
                    "Delivery time window end must be after start time");
        }

        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Customer not found"));

        String requestCode = generateUniqueCode();
        DeliveryRequest entity = DeliveryRequest.builder()
                .requestCode(requestCode)
                .customer(customer)
                .recipientName(dto.recipientName().trim())
                .recipientPhone(dto.recipientPhone().trim())
                .deliveryAddress(dto.deliveryAddress().trim())
                .coordX(dto.coordX())
                .coordY(dto.coordY())
                .itemType(dto.itemType().trim())
                .weightKg(dto.weightKg())
                .dimensionsCm(dto.dimensionsCm().trim())
                .timeWindowStart(dto.timeWindowStart())
                .timeWindowEnd(dto.timeWindowEnd())
                .status(RequestStatus.PENDING)
                .build();

        DeliveryRequest saved = requestRepository.save(entity);
        notificationService.createNotification(
                customer,
                "Yêu cầu " + saved.getRequestCode() + " đã được gửi",
                "Yêu cầu giao hàng tới " + saved.getDeliveryAddress() + " đang chờ Quản lý xét duyệt.",
                NotificationType.INFO,
                saved.getRequestCode()
        );

        return DeliveryRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DeliveryRequestResponse> listMyRequests(UUID customerId, RequestStatus status) {
        List<DeliveryRequest> list = (status == null)
                ? requestRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                : requestRepository.findByCustomerIdAndStatusOrderByCreatedAtDesc(customerId, status);

        return list.stream().map(DeliveryRequestResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DeliveryRequestResponse getMyRequest(UUID customerId, UUID requestId) {
        DeliveryRequest req = requestRepository.findByIdAndCustomerId(requestId, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND",
                        "Delivery request not found"));
        return DeliveryRequestResponse.from(req);
    }

    @Transactional
    public DeliveryRequestResponse cancelMyRequest(UUID customerId, UUID requestId) {
        DeliveryRequest req = requestRepository.findByIdAndCustomerId(requestId, customerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND",
                        "Delivery request not found"));

        if (req.getStatus() != RequestStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "CANNOT_CANCEL_REQUEST",
                    "Only pending requests can be cancelled before approval or planning");
        }

        req.setStatus(RequestStatus.CANCELLED);
        DeliveryRequest saved = requestRepository.save(req);

        notificationService.createNotification(
                saved.getCustomer(),
                "Đã hủy yêu cầu " + saved.getRequestCode(),
                "Yêu cầu giao hàng tới " + saved.getDeliveryAddress() + " đã được hủy theo yêu cầu của bạn.",
                NotificationType.WARNING,
                saved.getRequestCode()
        );

        return DeliveryRequestResponse.from(saved);
    }

    private String generateUniqueCode() {
        for (int i = 0; i < 10; i++) {
            int num = ThreadLocalRandom.current().nextInt(1000, 9999);
            String candidate = "REQ-" + num;
            if (!requestRepository.existsByRequestCode(candidate)) {
                return candidate;
            }
        }
        return "REQ-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
