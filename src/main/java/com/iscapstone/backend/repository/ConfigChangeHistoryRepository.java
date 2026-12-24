package com.iscapstone.backend.repository;

import com.iscapstone.backend.entity.ConfigChangeHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfigChangeHistoryRepository extends JpaRepository<ConfigChangeHistory, UUID> {
    List<ConfigChangeHistory> findAllByOrderByChangedAtDesc();
    List<ConfigChangeHistory> findTop10ByOrderByChangedAtDesc();
}
