package com.dppr.fraud.audit;

import com.dppr.common.entity.AuditLog;
import com.dppr.fraud.repository.FraudAuditLogRepository;
import com.dppr.common.dto.FraudCheckResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FraudAuditLogger {

    private final FraudAuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    /**
     * Logs all fraud flags to the audit_logs table with metadata.
     */
    public void logFraudFlag(UUID paymentId, FraudCheckResult result) {
        log.info("Logging fraud flag for payment: {}", paymentId);
        try {
            String metadata = objectMapper.writeValueAsString(result);
            AuditLog auditLog = AuditLog.builder()
                    .entityType("PAYMENT")
                    .entityId(paymentId)
                    .action("FRAUD_FLAGGED")
                    .metadata(metadata)
                    .build();
            auditLogRepository.save(auditLog);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize FraudCheckResult to JSON for audit log.", e);
        }
    }
}
