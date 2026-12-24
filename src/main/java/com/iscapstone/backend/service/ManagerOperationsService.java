package com.iscapstone.backend.service;

import com.iscapstone.backend.dto.customer.DeliveryRequestResponse;
import com.iscapstone.backend.dto.manager.CreateDroneRequest;
import com.iscapstone.backend.dto.manager.DeliveryOrderResponse;
import com.iscapstone.backend.dto.manager.DroneResponse;
import com.iscapstone.backend.dto.manager.ImportDtos.ConfirmImportRequest;
import com.iscapstone.backend.dto.manager.ImportDtos.ImportPreviewResponse;
import com.iscapstone.backend.dto.manager.ImportDtos.ImportRowDto;
import com.iscapstone.backend.entity.DeliveryOrder;
import com.iscapstone.backend.entity.DeliveryRequest;
import com.iscapstone.backend.entity.Drone;
import com.iscapstone.backend.entity.DroneStatus;
import com.iscapstone.backend.entity.NotificationType;
import com.iscapstone.backend.entity.OrderSource;
import com.iscapstone.backend.entity.OrderStatus;
import com.iscapstone.backend.entity.RequestStatus;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.DeliveryOrderRepository;
import com.iscapstone.backend.repository.DeliveryRequestRepository;
import com.iscapstone.backend.repository.DroneRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ManagerOperationsService {

    private final DeliveryRequestRepository requestRepository;
    private final DeliveryOrderRepository orderRepository;
    private final DroneRepository droneRepository;
    private final AdminConfigService adminConfigService;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public List<DeliveryRequestResponse> listRequests(RequestStatus status) {
        List<DeliveryRequest> list = (status == null)
                ? requestRepository.findAllByOrderByCreatedAtDesc()
                : requestRepository.findByStatusOrderByCreatedAtDesc(status);
        return list.stream().map(DeliveryRequestResponse::from).toList();
    }

    @Transactional
    public DeliveryOrderResponse approveRequest(UUID requestId) {
        DeliveryRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND",
                        "Delivery request not found"));

        if (req.getStatus() != RequestStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "REQUEST_ALREADY_PROCESSED",
                    "Only pending requests can be approved");
        }

        double maxWeight = adminConfigService.getOrCreateConfigEntity().getRuleMaxOrderWeightKg();
        if (req.getWeightKg() > maxWeight) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "WEIGHT_LIMIT_EXCEEDED",
                    "Package weight (" + req.getWeightKg() + " kg) exceeds maximum allowed weight (" + maxWeight + " kg)");
        }

        req.setStatus(RequestStatus.APPROVED);
        requestRepository.save(req);

        DeliveryOrder order = DeliveryOrder.builder()
                .orderCode(generateUniqueOrderCode())
                .source(OrderSource.REQUEST)
                .request(req)
                .recipientName(req.getRecipientName())
                .deliveryAddress(req.getDeliveryAddress())
                .coordX(req.getCoordX())
                .coordY(req.getCoordY())
                .weightKg(req.getWeightKg())
                .timeWindowStart(req.getTimeWindowStart())
                .timeWindowEnd(req.getTimeWindowEnd())
                .status(OrderStatus.READY)
                .build();

        DeliveryOrder savedOrder = orderRepository.save(order);

        notificationService.createNotification(
                req.getCustomer(),
                "Yêu cầu " + req.getRequestCode() + " đã được duyệt",
                "Đơn hàng " + savedOrder.getOrderCode() + " giao tới " + req.getDeliveryAddress() + " đã sẵn sàng lập kế hoạch bay.",
                NotificationType.SUCCESS,
                req.getRequestCode()
        );

        return DeliveryOrderResponse.from(savedOrder);
    }

    @Transactional
    public DeliveryRequestResponse rejectRequest(UUID requestId, String reason) {
        DeliveryRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND",
                        "Delivery request not found"));

        if (req.getStatus() != RequestStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "REQUEST_ALREADY_PROCESSED",
                    "Only pending requests can be rejected");
        }

        String finalReason = (reason != null && !reason.isBlank())
                ? reason.trim()
                : "Không đáp ứng điều kiện vận hành.";

        req.setStatus(RequestStatus.REJECTED);
        req.setRejectionReason(finalReason);
        DeliveryRequest saved = requestRepository.save(req);

        notificationService.createNotification(
                req.getCustomer(),
                "Yêu cầu " + req.getRequestCode() + " bị từ chối",
                "Lý do: " + finalReason,
                NotificationType.DANGER,
                req.getRequestCode()
        );

        return DeliveryRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DeliveryOrderResponse> listOrders(String search, OrderStatus status) {
        String q = search == null ? "" : search.trim().toLowerCase();
        return orderRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(o -> q.isEmpty()
                        || o.getOrderCode().toLowerCase().contains(q)
                        || o.getRecipientName().toLowerCase().contains(q)
                        || o.getDeliveryAddress().toLowerCase().contains(q))
                .filter(o -> status == null || o.getStatus() == status)
                .map(DeliveryOrderResponse::from)
                .toList();
    }

    @Transactional
    public DeliveryOrderResponse updateOrderStatus(UUID orderId, OrderStatus status) {
        DeliveryOrder order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORDER_NOT_FOUND", "Order not found"));
        order.setStatus(status);
        return DeliveryOrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public List<DroneResponse> listDrones() {
        return droneRepository.findAll().stream()
                .map(DroneResponse::from)
                .toList();
    }

    @Transactional
    public DroneResponse addDrone(CreateDroneRequest req) {
        String code = req.code().trim().toUpperCase();
        if (droneRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "DRONE_CODE_EXISTS",
                    "A drone with code " + code + " already exists");
        }

        Drone drone = Drone.builder()
                .code(code)
                .name(req.name().trim())
                .maxPayloadKg(req.maxPayloadKg())
                .flightSpeedMs(req.flightSpeedMs())
                .batteryCapacityWh(req.batteryCapacityWh())
                .batteryPercent(req.batteryPercent() != null ? req.batteryPercent() : 100)
                .status(DroneStatus.AVAILABLE)
                .build();

        return DroneResponse.from(droneRepository.save(drone));
    }

    @Transactional
    public DroneResponse updateDroneStatus(UUID droneId, DroneStatus status) {
        Drone drone = droneRepository.findById(droneId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DRONE_NOT_FOUND", "Drone not found"));
        drone.setStatus(status);
        return DroneResponse.from(droneRepository.save(drone));
    }

    @Transactional(readOnly = true)
    public ImportPreviewResponse previewCsvImport(OrderSource source, String csvContent) {
        double maxWeight = adminConfigService.getOrCreateConfigEntity().getRuleMaxOrderWeightKg();
        String[] rawLines = csvContent.split("\\r?\\n");
        List<String> lines = new ArrayList<>();
        for (String line : rawLines) {
            if (!line.trim().isEmpty()) {
                lines.add(line.trim());
            }
        }

        if (lines.size() < 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_DATASET",
                    "Dataset must include a header row and at least one data row");
        }

        List<ImportRowDto> parsed = new ArrayList<>();
        int validCount = 0;

        for (int i = 1; i < lines.size(); i++) {
            String[] cols = lines.get(i).split(",", -1);
            String recipientName = cols.length > 0 ? cols[0].trim() : "";
            String deliveryAddress = cols.length > 1 ? cols[1].trim() : "";
            String coordXStr = cols.length > 2 ? cols[2].trim() : "";
            String coordYStr = cols.length > 3 ? cols[3].trim() : "";
            String weightStr = cols.length > 4 ? cols[4].trim() : "";
            String twStart = cols.length > 5 && !cols[5].trim().isEmpty() ? cols[5].trim() : "09:00";
            String twEnd = cols.length > 6 && !cols[6].trim().isEmpty() ? cols[6].trim() : "11:00";

            List<String> errors = new ArrayList<>();
            if (recipientName.isEmpty()) errors.add("Thiếu tên người nhận");
            if (deliveryAddress.isEmpty()) errors.add("Thiếu địa chỉ");

            double coordX = parseDoubleSafe(coordXStr);
            double coordY = parseDoubleSafe(coordYStr);
            double weightKg = parseDoubleSafe(weightStr);

            if (Double.isNaN(coordX) || coordX < 0 || coordX > 100) errors.add("coordX phải từ 0–100");
            if (Double.isNaN(coordY) || coordY < 0 || coordY > 100) errors.add("coordY phải từ 0–100");
            if (Double.isNaN(weightKg) || weightKg <= 0) {
                errors.add("Khối lượng không hợp lệ");
            } else if (weightKg > maxWeight) {
                errors.add("Vượt tải tối đa (" + maxWeight + " kg)");
            }
            if (twStart.compareTo(twEnd) >= 0) {
                errors.add("Khung giờ không hợp lệ");
            }

            boolean valid = errors.isEmpty();
            if (valid) validCount++;

            parsed.add(new ImportRowDto(
                    i + 1,
                    recipientName,
                    deliveryAddress,
                    Double.isNaN(coordX) ? -1 : coordX,
                    Double.isNaN(coordY) ? -1 : coordY,
                    Double.isNaN(weightKg) ? -1 : weightKg,
                    twStart,
                    twEnd,
                    errors,
                    valid
            ));
        }

        return new ImportPreviewResponse(source, parsed.size(), validCount, parsed.size() - validCount, parsed);
    }

    @Transactional
    public List<DeliveryOrderResponse> confirmCsvImport(ConfirmImportRequest request) {
        double maxWeight = adminConfigService.getOrCreateConfigEntity().getRuleMaxOrderWeightKg();
        List<DeliveryOrder> toSave = new ArrayList<>();

        for (ImportRowDto row : request.validRows()) {
            if (!row.valid() || row.weightKg() <= 0 || row.weightKg() > maxWeight) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMPORT_ROW",
                        "Row #" + row.rowNumber() + " failed validation and cannot be imported");
            }
            toSave.add(DeliveryOrder.builder()
                    .orderCode(generateUniqueOrderCode())
                    .source(request.source())
                    .recipientName(row.recipientName().trim())
                    .deliveryAddress(row.deliveryAddress().trim())
                    .coordX(row.coordX())
                    .coordY(row.coordY())
                    .weightKg(row.weightKg())
                    .timeWindowStart(row.timeWindowStart())
                    .timeWindowEnd(row.timeWindowEnd())
                    .status(OrderStatus.READY)
                    .build());
        }

        return orderRepository.saveAll(toSave).stream()
                .map(DeliveryOrderResponse::from)
                .toList();
    }

    private double parseDoubleSafe(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            return Double.NaN;
        }
    }

    private String generateUniqueOrderCode() {
        for (int i = 0; i < 10; i++) {
            int num = ThreadLocalRandom.current().nextInt(2000, 9999);
            String candidate = "ORD-" + num;
            if (!orderRepository.existsByOrderCode(candidate)) {
                return candidate;
            }
        }
        return "ORD-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
