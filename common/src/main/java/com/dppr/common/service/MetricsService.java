package com.dppr.common.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicInteger;

@Service
public class MetricsService {

    private final Counter paymentsCreatedCounter;
    private final Counter paymentsSuccessCounter;
    private final Counter paymentsFailedCounter;
    private final Counter paymentsDuplicateCounter;
    private final Counter ledgerImbalanceCounter;
    private final Timer paymentProcessingTimer;
    private final AtomicInteger dlqSize;

    public MetricsService(MeterRegistry meterRegistry) {
        this.paymentsCreatedCounter = Counter.builder("dppr.payments.created")
                .description("Total number of payments created")
                .register(meterRegistry);

        this.paymentsSuccessCounter = Counter.builder("dppr.payments.success")
                .description("Total number of successful payments")
                .register(meterRegistry);

        this.paymentsFailedCounter = Counter.builder("dppr.payments.failed")
                .description("Total number of failed payments")
                .register(meterRegistry);

        this.paymentsDuplicateCounter = Counter.builder("dppr.payments.duplicate")
                .description("Total number of duplicate payments detected")
                .register(meterRegistry);

        this.ledgerImbalanceCounter = Counter.builder("dppr.ledger.imbalance")
                .description("Total number of ledger imbalances detected")
                .register(meterRegistry);

        this.paymentProcessingTimer = Timer.builder("dppr.payment.processing.duration")
                .description("Time taken to process a payment")
                .register(meterRegistry);

        this.dlqSize = new AtomicInteger(0);
        Gauge.builder("dppr.dlq.size", dlqSize, AtomicInteger::get)
                .description("Current size of the Dead Letter Queue")
                .register(meterRegistry);
    }

    public void incrementPaymentsCreated() {
        paymentsCreatedCounter.increment();
    }

    public void incrementPaymentsSuccess() {
        paymentsSuccessCounter.increment();
    }

    public void incrementPaymentsFailed() {
        paymentsFailedCounter.increment();
    }

    public void incrementPaymentsDuplicate() {
        paymentsDuplicateCounter.increment();
    }

    public void incrementLedgerImbalance() {
        ledgerImbalanceCounter.increment();
    }

    public Timer getPaymentProcessingTimer() {
        return paymentProcessingTimer;
    }

    public void updateDlqSize(int size) {
        dlqSize.set(size);
    }
}
