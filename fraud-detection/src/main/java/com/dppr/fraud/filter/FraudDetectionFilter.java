package com.dppr.fraud.filter;

import com.dppr.common.dto.FraudCheckResult;
import com.dppr.common.exception.FraudDetectedException;
import com.dppr.fraud.audit.FraudAuditLogger;
import com.dppr.fraud.service.FraudDetectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class FraudDetectionFilter {

    private final FraudDetectionService fraudDetectionService;
    private final FraudAuditLogger fraudAuditLogger;

    /**
     * Intercepts the payment object to evaluate fraud rules.
     * Throws an exception if fraud is detected, preventing further processing
     * and Kafka publishing.
     */
    public void enforceFraudRules(UUID paymentId, UUID userId, BigDecimal amount) {
        log.info("Running fraud detection filter on payment: {}", paymentId);

        FraudCheckResult result = fraudDetectionService.evaluate(paymentId, userId, amount);

        if (result.isFraudulent()) {
            log.warn("Fraud detected! Reason: {}, Risk Score: {}", result.getReason(), result.getRiskScore());

            // Log the flag to the audit trail
            fraudAuditLogger.logFraudFlag(paymentId, result);

            // Abort processing before Kafka publish
            throw new FraudDetectedException(String.format("Payment flagged for fraud: %s (Risk Score: %d)",
                    result.getReason(), result.getRiskScore()));
        }
    }
}
