package com.dppr.reconciliation.service;

import com.dppr.common.dto.ReconciliationMismatch;
import com.dppr.reconciliation.entity.ReconciliationReport;
import com.dppr.reconciliation.repository.ReconciliationReportRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReconciliationReportService {

    private final ReconciliationReportRepository repository;
    private final ObjectMapper objectMapper;

    @Transactional
    public ReconciliationReport saveReport(List<ReconciliationMismatch> mismatches) {
        log.info("Saving reconciliation report with {} mismatches", mismatches.size());

        String reportSummary = "[]";
        try {
            reportSummary = objectMapper.writeValueAsString(mismatches);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize mismatch list for report summary", e);
        }

        ReconciliationReport report = ReconciliationReport.builder()
                .mismatchCount(mismatches.size())
                .reportSummary(reportSummary)
                .build();

        return repository.save(report);
    }

    public List<ReconciliationReport> getAllReports() {
        return repository.findAll();
    }

    public ReconciliationReport getReportById(java.util.UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reconciliation report not found for id: " + id));
    }
}
