package com.dppr.common.service;

import com.dppr.common.entity.AuditLog;
import com.dppr.common.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Reusable audit logging method to centralize AuditLog tracking.
     */
    public void logEvent(String entityType, UUID entityId, String action, String metadata) {
        log.info("Logging audit event - Type: {}, ID: {}, Action: {}", entityType, entityId, action);
        AuditLog auditLog = java.util.Objects.requireNonNull(AuditLog.builder()
                .entityType(entityType)
                .entityId(entityId)
                .action(action)
                .metadata(metadata)
                .build());
        auditLogRepository.save(auditLog);
    }
}
