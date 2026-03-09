package com.dppr.payment.service;

import com.dppr.common.dto.PaymentRequestDTO;
import com.dppr.common.dto.PaymentResponseDTO;
import com.dppr.common.dto.FraudCheckResult;
import com.dppr.common.exception.DuplicatePaymentException;
import com.dppr.common.exception.FraudDetectedException;
import com.dppr.common.service.AuditLogService;
import com.dppr.common.service.MetricsService;
import com.dppr.fraud.filter.FraudDetectionFilter;
import com.dppr.payment.entity.Payment;
import com.dppr.payment.repository.PaymentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Timer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private IdempotencyKeyValidator idempotencyValidator;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private FraudDetectionFilter fraudDetectionFilter;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private MetricsService metricsService;
    @Mock
    private Timer timer;

    @InjectMocks
    private PaymentService paymentService;

    @BeforeEach
    void setup() {
        lenient().when(metricsService.getPaymentProcessingTimer()).thenReturn(timer);
    }

    @Test
    void testSuccessfulPayment() throws Exception {
        PaymentRequestDTO req = new PaymentRequestDTO(UUID.randomUUID(), new BigDecimal("100.00"), "USD", "key-123");
        Payment savedPayment = new Payment();
        savedPayment.setId(UUID.randomUUID());
        savedPayment.setUserId(req.getUserId());
        savedPayment.setAmount(req.getAmount());

        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(kafkaTemplate.send(anyString(), anyString(), any())).thenReturn(null);

        PaymentResponseDTO res = paymentService.processPayment(req);

        assertNotNull(res);
        verify(idempotencyValidator).validateNewRequest("key-123");
        verify(fraudDetectionFilter).enforceFraudRules(savedPayment.getId(), savedPayment.getUserId(),
                savedPayment.getAmount());
        verify(kafkaTemplate).send(eq("payment.created"), eq(savedPayment.getId().toString()), any());
        verify(idempotencyValidator).cacheSuccessfulResponse(eq("key-123"), any());
        verify(metricsService).incrementPaymentsSuccess();
    }

    @Test
    void testDuplicatePaymentPrevented() {
        PaymentRequestDTO req = new PaymentRequestDTO(UUID.randomUUID(), new BigDecimal("100.00"), "USD", "dup-key");

        doThrow(new DuplicatePaymentException("Duplicate payment")).when(idempotencyValidator)
                .validateNewRequest("dup-key");

        assertThrows(DuplicatePaymentException.class, () -> paymentService.processPayment(req));

        verify(paymentRepository, never()).save(any());
        verify(metricsService, never()).incrementPaymentsCreated();
    }

    @Test
    void testFraudFlagged() throws Exception {
        PaymentRequestDTO req = new PaymentRequestDTO(UUID.randomUUID(), new BigDecimal("200000.00"), "USD",
                "fraud-key");
        Payment savedPayment = new Payment();
        savedPayment.setId(UUID.randomUUID());
        savedPayment.setUserId(req.getUserId());
        savedPayment.setAmount(req.getAmount());

        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);

        doThrow(new FraudDetectedException("Fraud!")).when(fraudDetectionFilter)
                .enforceFraudRules(savedPayment.getId(), savedPayment.getUserId(), savedPayment.getAmount());

        assertThrows(FraudDetectedException.class, () -> paymentService.processPayment(req));

        verify(kafkaTemplate, never()).send(anyString(), anyString(), any());
    }

    @Test
    void testKafkaEventPublished() throws Exception {
        PaymentRequestDTO req = new PaymentRequestDTO(UUID.randomUUID(), new BigDecimal("50.00"), "USD", "key-456");
        Payment savedPayment = new Payment();
        savedPayment.setId(UUID.randomUUID());
        savedPayment.setUserId(req.getUserId());
        savedPayment.setAmount(req.getAmount());

        when(paymentRepository.save(any(Payment.class))).thenReturn(savedPayment);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        paymentService.processPayment(req);

        verify(kafkaTemplate, times(1)).send(eq("payment.created"), eq(savedPayment.getId().toString()), any());
    }
}
