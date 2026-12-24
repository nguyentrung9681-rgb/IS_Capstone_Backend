package com.iscapstone.backend.dto.admin;

import java.util.List;

public record AdminDashboardResponse(
        long totalUsers,
        long activeUsers,
        long lockedUsers,
        long adminCount,
        long managerCount,
        long customerCount,
        long totalDrones,
        long availableDrones,
        SystemConfigResponse config,
        List<ConfigChangeHistoryResponse> recentConfigChanges
) {
}
