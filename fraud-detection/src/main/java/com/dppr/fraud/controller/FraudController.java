package com.dppr.fraud.controller;

import com.dppr.common.entity.AuditLog;
import com.dppr.fraud.repository.FraudAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fraud")
@RequiredArgsConstructor
public class FraudController {

    private final FraudAuditLogRepository fraudAuditLogRepository;

    /**
     * Retrieves all flagged fraud occurrences.
     * Restricted to Admin only.
     */
    @GetMapping("/flags")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditLog>> getFraudFlags() {
        return ResponseEntity.ok(fraudAuditLogRepository.findByEntityTypeAndAction("PAYMENT", "FRAUD_FLAGGED"));
    }
}
