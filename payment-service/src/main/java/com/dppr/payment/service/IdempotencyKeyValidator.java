package com.dppr.payment.service;

import com.dppr.common.exception.DuplicatePaymentException;
import com.dppr.payment.entity.Payment;
import com.dppr.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyKeyValidator {

    private final RedisTemplate<String, String> idempotencyRedisTemplate;
    private final PaymentRepository paymentRepository;

    private static final String IDEMPOTENCY_PREFIX = "payment:idem:";
    private static final Duration TTL = Duration.ofHours(24);
    private static final String PROCESSING_STATUS = "PROCESSING";

    /**
     * Validates the idempotency key.
     * Uses atomic setIfAbsent to prevent race conditions on the fast path.
     * Falls back to PostgreSQL check if Redis is cleared/restarted.
     * 
     * @param idempotencyKey the unique key from the client
     */
    public void validateNewRequest(String idempotencyKey) {
        String redisKey = IDEMPOTENCY_PREFIX + idempotencyKey;

        // 1. Fast Path: Check and lock in Redis atomically
        Boolean isNewKey = idempotencyRedisTemplate.opsForValue().setIfAbsent(redisKey, PROCESSING_STATUS, TTL);

        if (Boolean.FALSE.equals(isNewKey)) {
            log.warn("Duplicate request detected in Redis (Fast Path). IdempotencyKey: {}", idempotencyKey);
            throw new DuplicatePaymentException("Duplicate payment request for key: " + idempotencyKey, idempotencyKey);
        }

        // 2. Slow Path: Check PostgreSQL (in case Redis was flushed but DB has the
        // record)
        if (paymentRepository.existsByIdempotencyKey(idempotencyKey)) {
            log.warn("Duplicate request detected in DB (Slow Path). IdempotencyKey: {}", idempotencyKey);
            throw new DuplicatePaymentException("Payment already exists in system for key: " + idempotencyKey,
                    idempotencyKey);
        }
    }

    /**
     * Retrieves the cached response from Redis or DB if it exists.
     * This can be used by an exception handler to return the previous response
     * immediately.
     */
    public String getCachedResponseOrStatus(String idempotencyKey) {
        String redisKey = IDEMPOTENCY_PREFIX + idempotencyKey;

        // Fast path read
        String cachedResponse = idempotencyRedisTemplate.opsForValue().get(redisKey);
        if (cachedResponse != null) {
            return cachedResponse;
        }

        // Slow path read
        Optional<Payment> dbPayment = paymentRepository.findByIdempotencyKey(idempotencyKey);
        return dbPayment.map(p -> "Payment ID: " + p.getId() + " - Status: " + p.getStatus().name()).orElse(null);
    }

    /**
     * Updates the Redis cache with the final serialized response payload once
     * processing is finish.
     * Subsequent duplicate requests will get this final payload.
     * 
     * @param idempotencyKey  the unique key
     * @param responsePayload the JSON serialized success or failure response
     */
    public void cacheFinalResponse(String idempotencyKey, String responsePayload) {
        String redisKey = IDEMPOTENCY_PREFIX + idempotencyKey;
        idempotencyRedisTemplate.opsForValue().set(redisKey, responsePayload, TTL);
        log.info("Cached final response for idempotency key: {}", idempotencyKey);
    }
}
