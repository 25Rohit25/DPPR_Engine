package com.dppr.reconciliation.controller;

import com.dppr.reconciliation.entity.ReconciliationReport;
import com.dppr.reconciliation.service.ReconciliationReportService;
import com.dppr.reconciliation.service.ReconciliationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reconciliation")
@RequiredArgsConstructor
public class ReconciliationController {

    private final ReconciliationService reconciliationService;
    private final ReconciliationReportService reportService;

    @GetMapping("/reports")
    public ResponseEntity<List<ReconciliationReport>> getAllReports() {
        return ResponseEntity.ok(reportService.getAllReports());
    }

    @GetMapping("/reports/{id}")
    public ResponseEntity<ReconciliationReport> getReportById(@PathVariable UUID id) {
        return ResponseEntity.ok(reportService.getReportById(id));
    }

    /**
     * Manual trigger for reconciliation tasks.
     * Restricted to those with the Admin authority.
     */
    @PostMapping("/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> triggerManualReconciliation() {
        reconciliationService.runReconciliation();
        return ResponseEntity.accepted().body("Reconciliation process manually triggered successfully.");
    }
}
