package com.iscapstone.backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iscapstone.backend.dto.dss.DssDtos.ConstraintCheckDto;
import com.iscapstone.backend.dto.dss.DssDtos.DeliveryPlanResponse;
import com.iscapstone.backend.dto.dss.DssDtos.DroneRouteDto;
import com.iscapstone.backend.dto.dss.DssDtos.DssComparisonResponse;
import com.iscapstone.backend.dto.dss.DssDtos.DssRunRequest;
import com.iscapstone.backend.dto.dss.DssDtos.ManagerDashboardResponse;
import com.iscapstone.backend.dto.dss.DssDtos.RouteStopDto;
import com.iscapstone.backend.entity.AlgorithmType;
import com.iscapstone.backend.entity.DeliveryOrder;
import com.iscapstone.backend.entity.DeliveryPlan;
import com.iscapstone.backend.entity.DeliveryRequest;
import com.iscapstone.backend.entity.Drone;
import com.iscapstone.backend.entity.DroneStatus;
import com.iscapstone.backend.entity.NotificationType;
import com.iscapstone.backend.entity.OrderStatus;
import com.iscapstone.backend.entity.RequestStatus;
import com.iscapstone.backend.entity.SystemConfig;
import com.iscapstone.backend.exception.ApiException;
import com.iscapstone.backend.repository.DeliveryOrderRepository;
import com.iscapstone.backend.repository.DeliveryPlanRepository;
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
public class DssService {

    private static final int START_CLOCK_MIN = 8 * 60 + 30; // 08:30 dispatch

    private final AdminConfigService adminConfigService;
    private final DroneRepository droneRepository;
    private final DeliveryOrderRepository orderRepository;
    private final DeliveryPlanRepository planRepository;
    private final DeliveryRequestRepository requestRepository;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Transactional
    public DssComparisonResponse simulateAndCompare(DssRunRequest req, String managerEmail) {
        SystemConfig cfg = adminConfigService.getOrCreateConfigEntity();
        List<Drone> drones = droneRepository.findAllById(req.droneIds()).stream()
                .filter(d -> d.getStatus() == DroneStatus.AVAILABLE)
                .toList();
        if (drones.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NO_AVAILABLE_DRONES",
                    "Selected drones must have AVAILABLE status");
        }

        List<DeliveryOrder> orders = orderRepository.findAllById(req.orderIds());
        if (orders.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NO_ORDERS_FOUND",
                    "No valid orders found for simulation");
        }

        String weather = (req.weatherCondition() != null && !req.weatherCondition().isBlank())
                ? req.weatherCondition().trim().toUpperCase()
                : cfg.getWeatherCondition();

        String scenario = (req.scenarioName() != null && !req.scenarioName().isBlank())
                ? req.scenarioName().trim()
                : "Scenario-" + System.currentTimeMillis() % 10000;

        SimResult nnRaw = runAlgorithm(AlgorithmType.NEAREST_NEIGHBOR, cfg, drones, orders, weather);
        SimResult eaRaw = runAlgorithm(AlgorithmType.ENERGY_AWARE, cfg, drones, orders, weather);

        double maxEnergy = Math.max(Math.max(nnRaw.totalEnergyWh, eaRaw.totalEnergyWh), 1.0);
        double maxTime = Math.max(Math.max(nnRaw.completionTimeMin, eaRaw.completionTimeMin), 1.0);

        double nnScore = computeDssScore(nnRaw, cfg, maxEnergy, maxTime);
        double eaScore = computeDssScore(eaRaw, cfg, maxEnergy, maxTime);

        DeliveryPlan nnPlan = persistPlan("PLAN-NN-", scenario, AlgorithmType.NEAREST_NEIGHBOR,
                weather, cfg, orders.size(), nnRaw, nnScore, managerEmail);
        DeliveryPlan eaPlan = persistPlan("PLAN-EA-", scenario, AlgorithmType.ENERGY_AWARE,
                weather, cfg, orders.size(), eaRaw, eaScore, managerEmail);

        return new DssComparisonResponse(toResponse(nnPlan, nnRaw.routes), toResponse(eaPlan, eaRaw.routes));
    }

    @Transactional(readOnly = true)
    public List<DeliveryPlanResponse> listPlans() {
        return planRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(p -> toResponse(p, deserializeRoutes(p.getRoutesJson())))
                .toList();
    }

    @Transactional(readOnly = true)
    public DeliveryPlanResponse getPlan(UUID planId) {
        DeliveryPlan plan = findPlanOrThrow(planId);
        return toResponse(plan, deserializeRoutes(plan.getRoutesJson()));
    }

    @Transactional
    public DeliveryPlanResponse selectPlan(UUID planId) {
        DeliveryPlan plan = findPlanOrThrow(planId);
        plan.setSelected(true);
        DeliveryPlan saved = planRepository.save(plan);

        List<DroneRouteDto> routes = deserializeRoutes(saved.getRoutesJson());
        for (DroneRouteDto route : routes) {
            for (RouteStopDto stop : route.stops()) {
                orderRepository.findById(stop.orderId()).ifPresent(order -> {
                    order.setStatus(OrderStatus.PLANNED);
                    order.setAssignedDroneCode(route.droneCode());
                    orderRepository.save(order);

                    DeliveryRequest linkedReq = order.getRequest();
                    if (linkedReq != null) {
                        linkedReq.setAssignedPlanCode(saved.getPlanCode());
                        linkedReq.setAssignedDroneCode(route.droneCode() + " (" + route.droneName() + ")");
                        linkedReq.setEstimatedArrival(stop.eta());
                        linkedReq.setEstimatedEnergyWh(stop.legEnergyWh());
                        requestRepository.save(linkedReq);

                        notificationService.createNotification(
                                linkedReq.getCustomer(),
                                "Đơn hàng " + linkedReq.getRequestCode() + " đã có lịch bay",
                                "Drone " + route.droneCode() + " dự kiến giao lúc " + stop.eta()
                                        + " (Kế hoạch " + saved.getPlanCode() + ").",
                                NotificationType.INFO,
                                linkedReq.getRequestCode()
                        );
                    }
                });
            }
        }

        return toResponse(saved, routes);
    }

    @Transactional(readOnly = true)
    public String exportComparisonCsv(UUID nnPlanId, UUID eaPlanId) {
        DeliveryPlan nn = findPlanOrThrow(nnPlanId);
        DeliveryPlan ea = findPlanOrThrow(eaPlanId);

        StringBuilder sb = new StringBuilder();
        sb.append("Metric,").append(nn.getPlanCode()).append(" (").append(nn.getAlgorithm()).append("),")
                .append(ea.getPlanCode()).append(" (").append(ea.getAlgorithm()).append(")\n");
        sb.append("Served Orders,").append(nn.getServedOrders()).append("/").append(nn.getTotalOrders())
                .append(",").append(ea.getServedOrders()).append("/").append(ea.getTotalOrders()).append("\n");
        sb.append("Total Energy (Wh),").append(nn.getTotalEnergyWh()).append(",").append(ea.getTotalEnergyWh()).append("\n");
        sb.append("Completion Time (min),").append(nn.getCompletionTimeMin()).append(",").append(ea.getCompletionTimeMin()).append("\n");
        sb.append("On-Time Rate (%),").append(nn.getOnTimeRate()).append("%,").append(ea.getOnTimeRate()).append("%\n");
        sb.append("Payload Constraint OK,").append(nn.isPayloadOk()).append(",").append(ea.isPayloadOk()).append("\n");
        sb.append("Battery Reserve OK,").append(nn.isReserveOk()).append(",").append(ea.isReserveOk()).append("\n");
        sb.append("DSS Score,").append(nn.getDssScore()).append(",").append(ea.getDssScore()).append("\n");
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public ManagerDashboardResponse getManagerDashboard() {
        long pendingRequests = requestRepository.countByStatus(RequestStatus.PENDING);
        long readyOrders = orderRepository.countByStatus(OrderStatus.READY);
        long plannedOrders = orderRepository.countByStatus(OrderStatus.PLANNED);
        long totalDrones = droneRepository.count();
        long availableDrones = droneRepository.countByStatus(DroneStatus.AVAILABLE);
        List<DeliveryPlanResponse> recentPlans = planRepository.findTop5ByOrderByCreatedAtDesc().stream()
                .map(p -> toResponse(p, deserializeRoutes(p.getRoutesJson())))
                .toList();

        return new ManagerDashboardResponse(
                pendingRequests, readyOrders, plannedOrders, totalDrones, availableDrones, recentPlans
        );
    }

    private SimResult runAlgorithm(
            AlgorithmType algorithm,
            SystemConfig cfg,
            List<Drone> drones,
            List<DeliveryOrder> orders,
            String weather) {

        double weatherPenalty = 1.0
                + ("WINDY".equals(weather) ? 0.12 : "LIGHT_RAIN".equals(weather) ? 0.18 : 0.0)
                + cfg.getWeatherRainPenaltyPercent() / 100.0;

        List<DeliveryOrder> remaining = new ArrayList<>(orders);
        List<DroneRouteDto> routes = new ArrayList<>();
        double totalEnergyWh = 0;
        int maxCompletionMin = 0;
        int servedCount = 0;
        int onTimeCount = 0;
        int payloadViolations = 0;
        int reserveViolations = 0;

        for (Drone drone : drones) {
            List<RouteStopDto> stops = new ArrayList<>();
            double curX = cfg.getDepotCoordX();
            double curY = cfg.getDepotCoordY();
            double currentLoad = 0;
            double routeEnergyWh = 0;
            double elapsedMin = 0;

            while (!remaining.isEmpty()) {
                int bestIdx = -1;
                double bestScore = Double.POSITIVE_INFINITY;

                for (int i = 0; i < remaining.size(); i++) {
                    DeliveryOrder cand = remaining.get(i);
                    if (currentLoad + cand.getWeightKg() > drone.getMaxPayloadKg()) {
                        continue;
                    }
                    double distM = distanceMeters(curX, curY, cand.getCoordX(), cand.getCoordY());
                    if (algorithm == AlgorithmType.NEAREST_NEIGHBOR) {
                        if (distM < bestScore) {
                            bestScore = distM;
                            bestIdx = i;
                        }
                    } else {
                        double returnDistM = distanceMeters(
                                cand.getCoordX(), cand.getCoordY(),
                                cfg.getDepotCoordX(), cfg.getDepotCoordY());
                        double loadFactor = 1.0 + (cand.getWeightKg() / drone.getMaxPayloadKg()) * 0.45;
                        int twEndMin = parseMinutes(cand.getTimeWindowEnd()) - START_CLOCK_MIN;
                        double urgency = Math.max(0, 120 - (twEndMin - elapsedMin)) * 12.0;
                        double score = distM * loadFactor + returnDistM * 0.15 - urgency;
                        if (score < bestScore) {
                            bestScore = score;
                            bestIdx = i;
                        }
                    }
                }

                if (bestIdx == -1) break;

                DeliveryOrder chosen = remaining.remove(bestIdx);
                double legDistM = distanceMeters(curX, curY, chosen.getCoordX(), chosen.getCoordY());
                double flightTimeSec = legDistM / drone.getFlightSpeedMs();
                double powerW = (cfg.getEnergyBasePowerW() + chosen.getWeightKg() * cfg.getEnergyPayloadFactorWPerKg())
                        * weatherPenalty;
                double legEnergyWh = powerW * (flightTimeSec / 3600.0) + cfg.getEnergyHoverPowerW() * (45.0 / 3600.0);

                elapsedMin += flightTimeSec / 60.0 + 2.0;
                double arrivalClockMin = START_CLOCK_MIN + elapsedMin;
                boolean onTime = arrivalClockMin <= parseMinutes(chosen.getTimeWindowEnd());

                currentLoad += chosen.getWeightKg();
                routeEnergyWh += legEnergyWh;
                servedCount++;
                if (onTime) onTimeCount++;

                stops.add(new RouteStopDto(
                        chosen.getId(),
                        chosen.getOrderCode(),
                        chosen.getRecipientName(),
                        chosen.getCoordX(),
                        chosen.getCoordY(),
                        chosen.getWeightKg(),
                        (int) Math.round(legDistM),
                        roundOneDecimal(legEnergyWh),
                        formatMinutes(arrivalClockMin),
                        onTime
                ));

                curX = chosen.getCoordX();
                curY = chosen.getCoordY();
            }

            if (!stops.isEmpty()) {
                double returnDistM = distanceMeters(curX, curY, cfg.getDepotCoordX(), cfg.getDepotCoordY());
                double returnTimeSec = returnDistM / drone.getFlightSpeedMs();
                double returnEnergyWh = (cfg.getEnergyBasePowerW() * weatherPenalty) * (returnTimeSec / 3600.0);
                routeEnergyWh += returnEnergyWh;
                elapsedMin += returnTimeSec / 60.0;

                double remainingBatteryPct = Math.max(0.0,
                        drone.getBatteryPercent() - (routeEnergyWh / drone.getBatteryCapacityWh()) * 100.0);
                if (remainingBatteryPct < cfg.getBatteryMinReservePercent()) {
                    reserveViolations++;
                }
                if (currentLoad > drone.getMaxPayloadKg()) {
                    payloadViolations++;
                }

                totalEnergyWh += routeEnergyWh;
                maxCompletionMin = Math.max(maxCompletionMin, (int) Math.round(elapsedMin));

                routes.add(new DroneRouteDto(
                        drone.getId(),
                        drone.getCode(),
                        drone.getName(),
                        roundOneDecimal(currentLoad),
                        roundOneDecimal(routeEnergyWh),
                        roundOneDecimal(remainingBatteryPct),
                        (int) Math.round(elapsedMin),
                        stops
                ));
            }
        }

        int onTimeRate = servedCount > 0 ? (int) Math.round((onTimeCount * 100.0) / servedCount) : 0;
        boolean batteryOk = routes.stream().allMatch(r -> r.remainingBatteryPct() > 0);
        ConstraintCheckDto constraints = new ConstraintCheckDto(
                payloadViolations == 0,
                batteryOk,
                reserveViolations == 0,
                onTimeRate >= 80
        );

        return new SimResult(
                servedCount,
                maxCompletionMin,
                onTimeRate,
                roundOneDecimal(totalEnergyWh),
                constraints,
                routes
        );
    }

    private double computeDssScore(SimResult res, SystemConfig cfg, double maxEnergy, double maxTime) {
        double energyScore = (1.0 - res.totalEnergyWh / (maxEnergy * 1.2)) * 100.0;
        double timeScore = (1.0 - res.completionTimeMin / (maxTime * 1.2)) * 100.0;
        double raw = energyScore * cfg.getWeightEnergy()
                + res.onTimeRate * cfg.getWeightOnTime()
                + timeScore * cfg.getWeightCompletionTime();
        return roundOneDecimal(raw);
    }

    private DeliveryPlan persistPlan(
            String prefix,
            String scenario,
            AlgorithmType algorithm,
            String weather,
            SystemConfig cfg,
            int totalOrders,
            SimResult res,
            double dssScore,
            String managerEmail) {
        String code = prefix + ThreadLocalRandom.current().nextInt(1000, 9999);
        DeliveryPlan plan = DeliveryPlan.builder()
                .planCode(code)
                .scenarioName(scenario)
                .algorithm(algorithm)
                .weatherCondition(weather)
                .depotName(cfg.getDepotName())
                .depotCoordX(cfg.getDepotCoordX())
                .depotCoordY(cfg.getDepotCoordY())
                .servedOrders(res.servedOrders)
                .totalOrders(totalOrders)
                .completionTimeMin(res.completionTimeMin)
                .onTimeRate(res.onTimeRate)
                .totalEnergyWh(res.totalEnergyWh)
                .dssScore(dssScore)
                .payloadOk(res.constraints.payloadOk())
                .batteryOk(res.constraints.batteryOk())
                .reserveOk(res.constraints.reserveOk())
                .timeWindowOk(res.constraints.timeWindowOk())
                .routesJson(serializeRoutes(res.routes))
                .selected(false)
                .createdBy(managerEmail)
                .build();
        return planRepository.save(plan);
    }

    private DeliveryPlanResponse toResponse(DeliveryPlan p, List<DroneRouteDto> routes) {
        return new DeliveryPlanResponse(
                p.getId(),
                p.getPlanCode(),
                p.getScenarioName(),
                p.getAlgorithm(),
                p.getWeatherCondition(),
                p.getDepotName(),
                p.getDepotCoordX(),
                p.getDepotCoordY(),
                p.getServedOrders(),
                p.getTotalOrders(),
                p.getTotalOrders() - p.getServedOrders(),
                p.getCompletionTimeMin(),
                p.getOnTimeRate(),
                p.getTotalEnergyWh(),
                p.getDssScore(),
                new ConstraintCheckDto(p.isPayloadOk(), p.isBatteryOk(), p.isReserveOk(), p.isTimeWindowOk()),
                routes,
                p.isSelected(),
                p.getCreatedBy(),
                p.getCreatedAt()
        );
    }

    private DeliveryPlan findPlanOrThrow(UUID id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PLAN_NOT_FOUND", "Delivery plan not found"));
    }

    private String serializeRoutes(List<DroneRouteDto> routes) {
        try {
            return objectMapper.writeValueAsString(routes);
        } catch (JsonProcessingException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SERIALIZATION_ERROR",
                    "Failed to serialize simulation routes");
        }
    }

    private List<DroneRouteDto> deserializeRoutes(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    private double distanceMeters(double x1, double y1, double x2, double y2) {
        double dx = x1 - x2;
        double dy = y1 - y2;
        return Math.sqrt(dx * dx + dy * dy) * 120.0;
    }

    private int parseMinutes(String hhmm) {
        String[] parts = (hhmm != null ? hhmm : "09:00").split(":");
        int h = Integer.parseInt(parts[0]);
        int m = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        return h * 60 + m;
    }

    private String formatMinutes(double totalMin) {
        int h = ((int) Math.floor(totalMin / 60.0)) % 24;
        int m = (int) Math.round(totalMin % 60.0);
        if (m == 60) {
            h = (h + 1) % 24;
            m = 0;
        }
        return String.format("%02d:%02d", h, m);
    }

    private double roundOneDecimal(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private record SimResult(
            int servedOrders,
            int completionTimeMin,
            int onTimeRate,
            double totalEnergyWh,
            ConstraintCheckDto constraints,
            List<DroneRouteDto> routes
    ) {}
}
