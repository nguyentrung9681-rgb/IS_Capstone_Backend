package com.iscapstone.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.iscapstone.backend.dto.dss.DssDtos.DssRunRequest;
import com.iscapstone.backend.entity.AlgorithmType;
import com.iscapstone.backend.entity.DeliveryOrder;
import com.iscapstone.backend.entity.DeliveryPlan;
import com.iscapstone.backend.entity.DeliveryRequest;
import com.iscapstone.backend.entity.Drone;
import com.iscapstone.backend.entity.DroneStatus;
import com.iscapstone.backend.entity.NotificationType;
import com.iscapstone.backend.entity.OrderSource;
import com.iscapstone.backend.entity.OrderStatus;
import com.iscapstone.backend.entity.RequestStatus;
import com.iscapstone.backend.entity.SystemConfig;
import com.iscapstone.backend.entity.User;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.DeliveryOrderRepository;
import com.iscapstone.backend.repository.DeliveryPlanRepository;
import com.iscapstone.backend.repository.DeliveryRequestRepository;
import com.iscapstone.backend.repository.DroneRepository;
import java.util.List;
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
class ManagerAndDssServiceTest {

    @Mock
    private DeliveryRequestRepository requestRepository;
    @Mock
    private DeliveryOrderRepository orderRepository;
    @Mock
    private DroneRepository droneRepository;
    @Mock
    private DeliveryPlanRepository planRepository;
    @Mock
    private AdminConfigService adminConfigService;
    @Mock
    private NotificationService notificationService;

    private ManagerOperationsService managerService;
    private DssService dssService;
    private SystemConfig defaultConfig;

    @BeforeEach
    void setUp() {
        managerService = new ManagerOperationsService(
                requestRepository, orderRepository, droneRepository, adminConfigService, notificationService);
        dssService = new DssService(
                adminConfigService, droneRepository, orderRepository, planRepository,
                requestRepository, notificationService, new ObjectMapper());

        defaultConfig = SystemConfig.builder()
                .id(1L)
                .droneMaxPayloadKg(5.0)
                .droneFlightSpeedMs(14.0)
                .droneBatteryCapacityWh(650.0)
                .energyBasePowerW(180.0)
                .energyPayloadFactorWPerKg(28.0)
                .energyHeadwindFactor(1.12)
                .energyHoverPowerW(210.0)
                .batteryMinReservePercent(20)
                .batteryCriticalThresholdPercent(10)
                .batteryRechargeTimeMin(35)
                .weatherCondition("CLEAR")
                .weatherWindSpeedMs(4.5)
                .weatherTemperatureC(27.0)
                .weatherRainPenaltyPercent(0)
                .weightEnergy(0.4)
                .weightOnTime(0.4)
                .weightCompletionTime(0.2)
                .ruleMaxOrderWeightKg(4.5)
                .ruleMaxPackageLengthCm(45)
                .ruleDefaultTimeWindowMin(60)
                .depotName("Depot Hoa Lac")
                .depotAddress("Hanoi")
                .depotCoordX(50.0)
                .depotCoordY(50.0)
                .build();
    }

    @Test
    void approveRequestCreatesOrderAndNotifiesCustomer() {
        UUID reqId = UUID.randomUUID();
        User customer = User.builder().id(UUID.randomUUID()).email("c@dronedss.local").build();
        DeliveryRequest req = DeliveryRequest.builder()
                .id(reqId)
                .requestCode("REQ-1002")
                .customer(customer)
                .recipientName("Le Thu Ha")
                .deliveryAddress("45 Nguyen Chi Thanh")
                .coordX(34)
                .coordY(22)
                .weightKg(1.5)
                .timeWindowStart("09:00")
                .timeWindowEnd("11:00")
                .status(RequestStatus.PENDING)
                .build();

        when(requestRepository.findById(reqId)).thenReturn(Optional.of(req));
        when(adminConfigService.getOrCreateConfigEntity()).thenReturn(defaultConfig);
        when(orderRepository.existsByOrderCode(anyString())).thenReturn(false);
        when(orderRepository.save(any(DeliveryOrder.class))).thenAnswer(inv -> {
            DeliveryOrder o = inv.getArgument(0);
            o.setId(UUID.randomUUID());
            return o;
        });

        var orderRes = managerService.approveRequest(reqId);

        assertThat(req.getStatus()).isEqualTo(RequestStatus.APPROVED);
        assertThat(orderRes.status()).isEqualTo(OrderStatus.READY);
        assertThat(orderRes.source()).isEqualTo(OrderSource.REQUEST);
        verify(notificationService).createNotification(
                eq(customer), anyString(), anyString(), eq(NotificationType.SUCCESS), eq("REQ-1002"));
    }

    @Test
    void approveRequestRejectsOverweightPackage() {
        UUID reqId = UUID.randomUUID();
        DeliveryRequest req = DeliveryRequest.builder()
                .id(reqId)
                .weightKg(6.0)
                .status(RequestStatus.PENDING)
                .build();

        when(requestRepository.findById(reqId)).thenReturn(Optional.of(req));
        when(adminConfigService.getOrCreateConfigEntity()).thenReturn(defaultConfig);

        assertThatThrownBy(() -> managerService.approveRequest(reqId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY));
    }

    @Test
    void previewCsvImportFlagsInvalidRows() {
        when(adminConfigService.getOrCreateConfigEntity()).thenReturn(defaultConfig);

        String csv = """
                recipientName,deliveryAddress,coordX,coordY,weightKg,timeWindowStart,timeWindowEnd
                Valid User,12 Xuan Thuy,30,40,2.0,09:00,11:00
                Overweight User,99 Giai Phong,120,40,7.5,09:00,11:00
                """;

        var preview = managerService.previewCsvImport(OrderSource.BENCHMARK_H1, csv);

        assertThat(preview.totalRows()).isEqualTo(2);
        assertThat(preview.validCount()).isEqualTo(1);
        assertThat(preview.invalidCount()).isEqualTo(1);
        assertThat(preview.rows().get(1).errors()).isNotEmpty();
    }

    @Test
    void simulateAndCompareGeneratesBothPlans() {
        UUID droneId = UUID.randomUUID();
        UUID o1Id = UUID.randomUUID();
        UUID o2Id = UUID.randomUUID();

        Drone drone = Drone.builder()
                .id(droneId)
                .code("DR-01")
                .name("Falcon-X1")
                .maxPayloadKg(5.0)
                .flightSpeedMs(14.0)
                .batteryCapacityWh(650.0)
                .batteryPercent(98)
                .status(DroneStatus.AVAILABLE)
                .build();

        DeliveryOrder o1 = DeliveryOrder.builder()
                .id(o1Id).orderCode("ORD-1").recipientName("A").deliveryAddress("Addr 1")
                .coordX(20).coordY(25).weightKg(1.5).timeWindowStart("08:30").timeWindowEnd("10:00")
                .status(OrderStatus.READY).build();
        DeliveryOrder o2 = DeliveryOrder.builder()
                .id(o2Id).orderCode("ORD-2").recipientName("B").deliveryAddress("Addr 2")
                .coordX(80).coordY(75).weightKg(2.0).timeWindowStart("09:00").timeWindowEnd("11:00")
                .status(OrderStatus.READY).build();

        when(adminConfigService.getOrCreateConfigEntity()).thenReturn(defaultConfig);
        when(droneRepository.findAllById(List.of(droneId))).thenReturn(List.of(drone));
        when(orderRepository.findAllById(List.of(o1Id, o2Id))).thenReturn(List.of(o1, o2));
        when(planRepository.save(any(DeliveryPlan.class))).thenAnswer(inv -> {
            DeliveryPlan p = inv.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });

        var comparison = dssService.simulateAndCompare(
                new DssRunRequest("H1 Test", List.of(droneId), List.of(o1Id, o2Id), "CLEAR"),
                "manager@dronedss.local"
        );

        assertThat(comparison.nearestNeighbor().algorithm()).isEqualTo(AlgorithmType.NEAREST_NEIGHBOR);
        assertThat(comparison.energyAware().algorithm()).isEqualTo(AlgorithmType.ENERGY_AWARE);
        assertThat(comparison.nearestNeighbor().servedOrders()).isEqualTo(2);
        assertThat(comparison.energyAware().servedOrders()).isEqualTo(2);
        assertThat(comparison.energyAware().routes()).hasSize(1);
    }
}
