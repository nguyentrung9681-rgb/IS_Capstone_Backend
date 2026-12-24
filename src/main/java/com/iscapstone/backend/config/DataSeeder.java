package com.iscapstone.backend.config;

import com.iscapstone.backend.entity.AccountStatus;
import com.iscapstone.backend.entity.DeliveryOrder;
import com.iscapstone.backend.entity.DeliveryRequest;
import com.iscapstone.backend.entity.Drone;
import com.iscapstone.backend.entity.DroneStatus;
import com.iscapstone.backend.entity.Notification;
import com.iscapstone.backend.entity.NotificationType;
import com.iscapstone.backend.entity.OrderSource;
import com.iscapstone.backend.entity.OrderStatus;
import com.iscapstone.backend.entity.RequestStatus;
import com.iscapstone.backend.entity.Role;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.repository.DeliveryOrderRepository;
import com.iscapstone.backend.repository.DeliveryRequestRepository;
import com.iscapstone.backend.repository.DroneRepository;
import com.iscapstone.backend.repository.NotificationRepository;
import com.iscapstone.backend.repository.UserRepository;
import com.iscapstone.backend.service.AdminConfigService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DroneRepository droneRepository;
    private final DeliveryRequestRepository deliveryRequestRepository;
    private final DeliveryOrderRepository deliveryOrderRepository;
    private final NotificationRepository notificationRepository;
    private final AdminConfigService adminConfigService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUserIfAbsent("admin@dronedss.local", "Admin@123", "System Administrator", Role.ADMIN);
        seedUserIfAbsent("manager@dronedss.local", "Manager@123", "Operations Manager", Role.MANAGER);
        User customer = seedUserIfAbsent("customer@dronedss.local", "Customer@123", "Sample Customer", Role.CUSTOMER);

        adminConfigService.getOrCreateConfigEntity();
        seedDronesIfEmpty();
        seedSampleRequestsAndNotifications(customer);
        seedSampleOrdersIfEmpty();
    }

    private User seedUserIfAbsent(String email, String rawPassword, String fullName, Role role) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User user = User.builder()
                    .email(email)
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .fullName(fullName)
                    .role(role)
                    .status(AccountStatus.ACTIVE)
                    .build();
            User saved = userRepository.save(user);
            log.info("Seeded default {} account: {}", role, email);
            return saved;
        });
    }

    private void seedDronesIfEmpty() {
        if (droneRepository.count() > 0) {
            return;
        }
        List<Drone> defaults = List.of(
                Drone.builder().code("DR-01").name("Falcon-X1").maxPayloadKg(5.0).flightSpeedMs(14.0).batteryCapacityWh(650).batteryPercent(98).status(DroneStatus.AVAILABLE).build(),
                Drone.builder().code("DR-02").name("Falcon-X2").maxPayloadKg(5.0).flightSpeedMs(14.0).batteryCapacityWh(650).batteryPercent(92).status(DroneStatus.AVAILABLE).build(),
                Drone.builder().code("DR-03").name("AeroCargo-S1").maxPayloadKg(4.5).flightSpeedMs(12.5).batteryCapacityWh(580).batteryPercent(86).status(DroneStatus.AVAILABLE).build(),
                Drone.builder().code("DR-04").name("AeroCargo-S2").maxPayloadKg(4.5).flightSpeedMs(12.5).batteryCapacityWh(580).batteryPercent(42).status(DroneStatus.CHARGING).build(),
                Drone.builder().code("DR-05").name("Swift-M1").maxPayloadKg(3.5).flightSpeedMs(16.0).batteryCapacityWh(520).batteryPercent(100).status(DroneStatus.MAINTENANCE).build()
        );
        droneRepository.saveAll(defaults);
        log.info("Seeded {} default drones", defaults.size());
    }

    private void seedSampleRequestsAndNotifications(User customer) {
        if (customer == null || deliveryRequestRepository.count() > 0) {
            return;
        }

        List<DeliveryRequest> requests = List.of(
                DeliveryRequest.builder()
                        .requestCode("REQ-1001")
                        .customer(customer)
                        .recipientName("Nguyễn Anh Tuấn")
                        .recipientPhone("0911222333")
                        .deliveryAddress("18 Hoàng Quốc Việt, Cầu Giấy")
                        .coordX(72)
                        .coordY(28)
                        .itemType("Thiết bị y tế")
                        .weightKg(1.8)
                        .dimensionsCm("25 x 20 x 15")
                        .timeWindowStart("09:00")
                        .timeWindowEnd("10:30")
                        .status(RequestStatus.APPROVED)
                        .assignedPlanCode("PLAN-EA-01")
                        .assignedDroneCode("DR-01 (Falcon-X1)")
                        .estimatedArrival("09:42")
                        .estimatedEnergyWh(118.0)
                        .build(),
                DeliveryRequest.builder()
                        .requestCode("REQ-1002")
                        .customer(customer)
                        .recipientName("Lê Thu Hà")
                        .recipientPhone("0933444555")
                        .deliveryAddress("45 Nguyễn Chí Thanh, Đống Đa")
                        .coordX(34)
                        .coordY(22)
                        .itemType("Tài liệu khẩn")
                        .weightKg(0.6)
                        .dimensionsCm("30 x 22 x 5")
                        .timeWindowStart("10:00")
                        .timeWindowEnd("11:30")
                        .status(RequestStatus.PENDING)
                        .build(),
                DeliveryRequest.builder()
                        .requestCode("REQ-1004")
                        .customer(customer)
                        .recipientName("Phạm Minh Châu")
                        .recipientPhone("0966111222")
                        .deliveryAddress("99 Phạm Hùng, Nam Từ Liêm")
                        .coordX(81)
                        .coordY(68)
                        .itemType("Hàng dễ vỡ")
                        .weightKg(6.2)
                        .dimensionsCm("50 x 40 x 35")
                        .timeWindowStart("14:00")
                        .timeWindowEnd("15:30")
                        .status(RequestStatus.REJECTED)
                        .rejectionReason("Khối lượng 6.2 kg vượt quá giới hạn tải trọng tối đa (4.5 kg).")
                        .build()
        );
        deliveryRequestRepository.saveAll(requests);

        if (notificationRepository.count() == 0) {
            notificationRepository.saveAll(List.of(
                    Notification.builder()
                            .recipient(customer)
                            .title("Yêu cầu REQ-1001 đã được duyệt")
                            .message("Đơn hàng giao tới 18 Hoàng Quốc Việt đã được đưa vào kế hoạch bay.")
                            .type(NotificationType.SUCCESS)
                            .relatedEntityId("REQ-1001")
                            .read(false)
                            .build(),
                    Notification.builder()
                            .recipient(customer)
                            .title("Yêu cầu REQ-1004 bị từ chối")
                            .message("Lý do: Khối lượng 6.2 kg vượt quá giới hạn tải trọng tối đa (4.5 kg).")
                            .type(NotificationType.DANGER)
                            .relatedEntityId("REQ-1004")
                            .read(false)
                            .build()
            ));
        }
        log.info("Seeded {} sample delivery requests", requests.size());
    }

    private void seedSampleOrdersIfEmpty() {
        if (deliveryOrderRepository.count() > 0) {
            return;
        }
        List<DeliveryOrder> orders = List.of(
                DeliveryOrder.builder().orderCode("ORD-2002").source(OrderSource.BENCHMARK_H1).recipientName("Điểm giao H1-02").deliveryAddress("Khu vực Bắc Từ Liêm (H1)").coordX(18).coordY(25).weightKg(1.4).timeWindowStart("08:30").timeWindowEnd("10:00").status(OrderStatus.READY).build(),
                DeliveryOrder.builder().orderCode("ORD-2003").source(OrderSource.BENCHMARK_H1).recipientName("Điểm giao H1-03").deliveryAddress("Khu vực Mỹ Đình (H1)").coordX(84).coordY(36).weightKg(2.2).timeWindowStart("09:00").timeWindowEnd("11:00").status(OrderStatus.READY).build(),
                DeliveryOrder.builder().orderCode("ORD-2004").source(OrderSource.BENCHMARK_H1).recipientName("Điểm giao H1-04").deliveryAddress("Khu vực Hà Đông (H1)").coordX(28).coordY(82).weightKg(1.9).timeWindowStart("09:30").timeWindowEnd("11:30").status(OrderStatus.READY).build(),
                DeliveryOrder.builder().orderCode("ORD-2005").source(OrderSource.BENCHMARK_H1).recipientName("Điểm giao H1-05").deliveryAddress("Khu vực Thanh Trì (H1)").coordX(76).coordY(79).weightKg(2.5).timeWindowStart("10:00").timeWindowEnd("12:00").status(OrderStatus.READY).build()
        );
        deliveryOrderRepository.saveAll(orders);
        log.info("Seeded {} sample delivery orders", orders.size());
    }
}
