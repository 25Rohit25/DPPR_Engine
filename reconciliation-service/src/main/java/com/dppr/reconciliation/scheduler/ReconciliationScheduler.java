package com.dppr.reconciliation.scheduler;

import com.dppr.reconciliation.service.ReconciliationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class ReconciliationScheduler {

    private final ReconciliationService reconciliationService;

    /**
     * Runs hourly constraint validation across the entire system.
     * Cron expression: "0 0 * * * *" -> Top of every hour.
     */
    @Scheduled(cron = "0 0 * * * *")
    public void scheduleReconciliationJob() {
        log.info("Triggering scheduled reconciliation job...");
        try {
            reconciliationService.runReconciliation();
        } catch (Exception e) {
            log.error("Failed to cleanly execute scheduled reconciliation job", e);
        }
    }
}
