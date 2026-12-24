package com.iscapstone.backend.service;

import com.iscapstone.backend.dto.customer.CreateDeliveryRequestDto;
import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.DeliveryRequest;
import com.iscapstone.backend.entity.NotificationType;
import com.iscapstone.backend.entity.RequestStatus;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.DeliveryRequestRepository;
import com.iscapstone.backend.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerRequestServiceTest {

    @Mock
    private DeliveryRequestRepository requestRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    private CustomerRequestService service;

    @BeforeEach
    void setUp() {
        service = new CustomerRequestService(requestRepository, userRepository, notificationService);
    }

    @Test
    void createRequestSavesPendingRequestAndSendsNotification() {
        UUID customerId = UUID.randomUUID();
        User customer = User.builder()
                .id(customerId)
                .email("customer@dronedss.local")
                .passwordHash("hash")
                .fullName("Sample Customer")
                .role(Role.CUSTOMER)
                .status(AccountStatus.ACTIVE)
                .build();

        when(userRepository.findById(customerId)).thenReturn(Optional.of(customer));
        when(requestRepository.existsByRequestCode(anyString())).thenReturn(false);
        when(requestRepository.save(any(DeliveryRequest.class))).thenAnswer(inv -> {
            DeliveryRequest r = inv.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        var dto = new CreateDeliveryRequestDto(
                "Nguyen Van B",
                "0912345678",
                "12 Xuan Thuy",
                60,
                40,
                "Documents",
                1.2,
                "30 x 20 x 10",
                "09:00",
                "11:00"
        );

        var res = service.createRequest(customerId, dto);

        assertThat(res.status()).isEqualTo(RequestStatus.PENDING);
        assertThat(res.requestCode()).startsWith("REQ-");
        verify(notificationService).createNotification(
                eq(customer), anyString(), anyString(), eq(NotificationType.INFO), eq(res.requestCode()));
    }

    @Test
    void createRequestRejectsInvalidTimeWindow() {
        UUID customerId = UUID.randomUUID();
        var dto = new CreateDeliveryRequestDto(
                "Nguyen Van B",
                "0912345678",
                "12 Xuan Thuy",
                60,
                40,
                "Documents",
                1.2,
                "30 x 20 x 10",
                "11:00",
                "09:00"
        );

        assertThatThrownBy(() -> service.createRequest(customerId, dto))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void cancelRequestSucceedsForPendingAndRejectsForApproved() {
        UUID customerId = UUID.randomUUID();
        UUID reqId = UUID.randomUUID();
        User customer = User.builder()
                .id(customerId)
                .email("customer@dronedss.local")
                .passwordHash("hash")
                .fullName("Sample Customer")
                .role(Role.CUSTOMER)
                .status(AccountStatus.ACTIVE)
                .build();

        DeliveryRequest pendingReq = DeliveryRequest.builder()
                .id(reqId)
                .requestCode("REQ-1002")
                .customer(customer)
                .deliveryAddress("45 Nguyen Chi Thanh")
                .status(RequestStatus.PENDING)
                .build();

        when(requestRepository.findByIdAndCustomerId(reqId, customerId)).thenReturn(Optional.of(pendingReq));
        when(requestRepository.save(any(DeliveryRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        var cancelled = service.cancelMyRequest(customerId, reqId);
        assertThat(cancelled.status()).isEqualTo(RequestStatus.CANCELLED);

        pendingReq.setStatus(RequestStatus.APPROVED);
        assertThatThrownBy(() -> service.cancelMyRequest(customerId, reqId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }
}
