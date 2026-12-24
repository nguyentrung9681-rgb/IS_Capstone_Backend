package com.iscapstone.backend.dto.admin;

import com.iscapstone.backend.entity.ConfigChangeHistory;
import java.time.Instant;
import java.util.UUID;

public record ConfigChangeHistoryResponse(
        UUID id,
        String section,
        String configKey,
        String oldValue,
        String newValue,
        String changedBy,
        Instant changedAt
) {
    public static ConfigChangeHistoryResponse from(ConfigChangeHistory entry) {
        return new ConfigChangeHistoryResponse(
                entry.getId(),
                entry.getSection(),
                entry.getConfigKey(),
                entry.getOldValue(),
                entry.getNewValue(),
                entry.getChangedBy(),
                entry.getChangedAt()
        );
    }
}
