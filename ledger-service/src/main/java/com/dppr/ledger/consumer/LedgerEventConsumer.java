package com.dppr.ledger.consumer;

import com.dppr.common.dto.PaymentEventDTO;
import com.dppr.common.enums.PaymentStatus;
import com.dppr.ledger.service.LedgerService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class LedgerEventConsumer {

    private final LedgerService ledgerService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "payment.processed", groupId = "ledger-service-group")
    public void consumePaymentProcessedEvent(ConsumerRecord<String, String> record) {
        log.info("Received message from payment.processed topic: Key: {}", record.key());

        try {
            PaymentEventDTO event = objectMapper.readValue(record.value(), PaymentEventDTO.class);

            if (PaymentStatus.SUCCESS.equals(event.getStatus())) {
                log.info("Processing successful payment event. Payment ID: {}", event.getPaymentId());

                // In a real application, fromAccountId and toAccountId would be resolved
                // beforehand,
                // perhaps populated by the transaction-processor, or looked up based on
                // UserID/Merchant rules.
                // Assuming they are available on the augmented event here.
                UUID fromAccountId = event.getFromAccountId() != null ? event.getFromAccountId() : event.getUserId();
                UUID toAccountId = event.getToAccountId() != null ? event.getToAccountId() : UUID.randomUUID(); // Mocking
                                                                                                                // receiver
                                                                                                                // if
                                                                                                                // null

                ledgerService.createDoubleEntry(
                        event.getPaymentId(),
                        event.getAmount(),
                        fromAccountId,
                        toAccountId);
            } else {
                log.debug("Ignoring payment event with status: {}", event.getStatus());
            }

        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize Kafka message. Value: {}", record.value(), e);
        } catch (Exception e) {
            log.error("Error processing ledger entry for payment task", e);
            throw e; // Rethrow to let Kafka consumer handling (like DLQ or Retries) manage failures
        }
    }
}
