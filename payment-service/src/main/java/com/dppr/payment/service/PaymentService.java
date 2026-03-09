package com.dppr.payment.service;

import com.dppr.common.dto.PaymentRequestDTO;
import com.dppr.common.dto.PaymentResponseDTO;
import com.dppr.common.entity.AuditLog;
import com.dppr.common.service.AuditLogService;
import com.dppr.common.service.MetricsService;
import com.dppr.fraud.filter.FraudDetectionFilter;
import com.dppr.payment.entity.Payment;
import com.dppr.payment.repository.PaymentRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final IdempotencyKeyValidator idempotencyValidator;
    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final FraudDetectionFilter fraudDetectionFilter;
    private final AuditLogService auditLogService;
    private final MetricsService metricsService;

    private static final String PAYMENT_CREATED_TOPIC = "payment.created";

    @Transactional
    public PaymentResponseDTO processPayment(PaymentRequestDTO requestDTO) {
        log.info("Processing payment for idempotency key: {}", requestDTO.getIdempotencyKey());

        long startTime = System.currentTimeMillis();

        // 1. Validate Idempotency (Fast + Slow Path)
        idempotencyValidator.validateNewRequest(requestDTO.getIdempotencyKey());

        // 2. Persist Payment with status=CREATED
        Payment payment = Payment.builder()
                .userId(requestDTO.getUserId())
                .amount(requestDTO.getAmount())
                .currency(requestDTO.getCurrency())
                .idempotencyKey(requestDTO.getIdempotencyKey())
                .status(PaymentStatus.CREATED)
                .build();

        payment = paymentRepository.save(payment);

        // 3. Save Audit Log
        saveAuditLog(payment, "PAYMENT_INITIATED");
        metricsService.incrementPaymentsCreated();

        // 4. Run Fraud Detection Filter over the created payment
        // Throws FraudDetectedException if illegal rules apply, rolling back the
        // transaction.
        fraudDetectionFilter.enforceFraudRules(payment.getId(), payment.getUserId(), payment.getAmount());

        // 5. Publish to Kafka
        publishToKafka(payment);

        // 6. Update Status to PROCESSING
        payment.setStatus(PaymentStatus.PROCESSING);
        paymentRepository.save(payment);

        saveAuditLog(payment, "PAYMENT_PROCESSING");

        // 7. Build the response
        PaymentResponseDTO response = PaymentResponseDTO.builder()
                .paymentId(payment.getId())
                .status(payment.getStatus())
                .message("Payment initiated successfully and is processing.")
                .build();

        // 8. Cache the final response payload for the Idempotency Validator
        try {
            String payload = objectMapper.writeValueAsString(response);
            idempotencyValidator.cacheFinalResponse(requestDTO.getIdempotencyKey(), payload);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize successful response for idempotency caching", e);
        }

        metricsService.incrementPaymentsSuccess();
        metricsService.getPaymentProcessingTimer().record(System.currentTimeMillis() - startTime,
                java.util.concurrent.TimeUnit.MILLISECONDS);

        return response;
    }

    private void publishToKafka(Payment payment) {
        log.info("Publishing payment event to Kafka. Payment ID: {}", payment.getId());
        kafkaTemplate.send(PAYMENT_CREATED_TOPIC, payment.getId().toString(), payment);
    }

    private void saveAuditLog(Payment payment, String action) {
        try {
            String metadata = objectMapper.writeValueAsString(payment);
            auditLogService.logEvent("PAYMENT", payment.getId(), action, metadata);
        } catch (JsonProcessingException e) {
            log.error("Failed to convert payment to JSON metadata for audit log", e);
        }
    }
}
