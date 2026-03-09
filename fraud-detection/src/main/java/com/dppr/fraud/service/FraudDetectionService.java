package com.dppr.fraud.service;

import com.dppr.common.dto.FraudCheckResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FraudDetectionService {

    private final StringRedisTemplate redisTemplate;

    /**
     * Executes the fraud rule engine against a given payment.
     */
    public FraudCheckResult evaluate(UUID paymentId, UUID userId, BigDecimal amount) {
        log.info("Evaluating fraud rules for payment: {}", paymentId);

        String userIdStr = userId.toString();

        // Rule 1: Velocity Check
        // If same user makes > 5 payments in 60 seconds -> flag
        String velocityKey = "fraud:velocity:" + userIdStr;
        Long paymentCount = redisTemplate.opsForValue().increment(velocityKey);

        if (paymentCount != null && paymentCount == 1L) {
            redisTemplate.expire(velocityKey, Duration.ofSeconds(60));
        }

        if (paymentCount != null && paymentCount > 5) {
            log.warn("Fraud Velocity Check Failed for User: {}", userIdStr);
            return FraudCheckResult.builder()
                    .isFraudulent(true)
                    .reason("Velocity Check: More than 5 payments in 60 seconds")
                    .riskScore(90)
                    .build();
        }

        // Rule 2: Large Amount
        // If amount > 100,000 -> flag for review
        if (amount.compareTo(new BigDecimal("100000")) > 0) {
            log.warn("Fraud Large Amount Check Failed for User: {}", userIdStr);
            return FraudCheckResult.builder()
                    .isFraudulent(true)
                    .reason("Large Amount: Transaction amount exceeds 100,000")
                    .riskScore(80)
                    .build();
        }

        // Rule 3: Duplicate Amount
        // Same user, same amount within 10 minutes -> flag
        String duplicateKey = "fraud:duplicate:" + userIdStr + ":" + amount;
        Boolean isNewAmount = redisTemplate.opsForValue().setIfAbsent(duplicateKey, "1", Duration.ofMinutes(10));

        if (Boolean.FALSE.equals(isNewAmount)) {
            log.warn("Fraud Duplicate Amount Check Failed for User: {}", userIdStr);
            return FraudCheckResult.builder()
                    .isFraudulent(true)
                    .reason("Duplicate Amount: Same amount processed within 10 minutes")
                    .riskScore(70)
                    .build();
        }

        // Passed all checks
        return FraudCheckResult.builder()
                .isFraudulent(false)
                .reason("Passed all checks")
                .riskScore(10)
                .build();
    }
}
