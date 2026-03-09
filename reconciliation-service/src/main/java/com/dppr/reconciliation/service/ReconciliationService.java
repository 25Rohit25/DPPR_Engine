package com.dppr.reconciliation.service;

import com.dppr.common.dto.ReconciliationMismatch;
import com.dppr.common.enums.MismatchType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReconciliationService {

    private final JdbcTemplate jdbcTemplate;
    private final ReconciliationReportService reportService;

    /**
     * Executes the reconciliation process.
     * Compares "payments" table against "ledger_entries" table directly using
     * JdbcTemplate
     * to avoid complex inter-module entity dependencies.
     */
    public void runReconciliation() {
        log.info("Starting scheduled reconciliation process...");
        List<ReconciliationMismatch> mismatches = new ArrayList<>();

        // Fetch all SUCCESS payments
        String paymentsQuery = "SELECT id, amount, status FROM payments WHERE status = 'SUCCESS'";
        List<Map<String, Object>> payments = jdbcTemplate.queryForList(paymentsQuery);

        for (Map<String, Object> paymentRow : payments) {
            UUID paymentId = (UUID) paymentRow.get("id");
            BigDecimal paymentAmount = (BigDecimal) paymentRow.get("amount");
            String paymentStatus = (String) paymentRow.get("status");

            // Consistency check on status (though we queried for SUCCESS, good to be safe)
            if (!"SUCCESS".equals(paymentStatus)) {
                mismatches.add(new ReconciliationMismatch(paymentId, MismatchType.STATUS_MISMATCH,
                        "Payment status is not SUCCESS but was processed"));
                continue;
            }

            // Fetch ledger entries for this payment
            String ledgerQuery = "SELECT id, entry_type, amount FROM ledger_entries WHERE transaction_id = ?";
            List<Map<String, Object>> ledgerEntries = jdbcTemplate.queryForList(ledgerQuery, paymentId);

            if (ledgerEntries.isEmpty()) {
                mismatches.add(new ReconciliationMismatch(paymentId, MismatchType.MISSING_LEDGER_ENTRY,
                        "No ledger entries found for successful payment"));
                continue;
            }

            long debitCount = ledgerEntries.stream().filter(e -> "DEBIT".equals(e.get("entry_type"))).count();
            long creditCount = ledgerEntries.stream().filter(e -> "CREDIT".equals(e.get("entry_type"))).count();

            // Check: exactly 1 DEBIT + 1 CREDIT
            if (debitCount != 1 || creditCount != 1) {
                mismatches.add(new ReconciliationMismatch(paymentId, MismatchType.DUPLICATE_ENTRY,
                        String.format("Expected 1 DEBIT and 1 CREDIT, found %d DEBIT and %d CREDIT", debitCount,
                                creditCount)));
                continue;
            }

            // Check: amounts match payment amount
            BigDecimal debitAmount = ledgerEntries.stream()
                    .filter(e -> "DEBIT".equals(e.get("entry_type")))
                    .map(e -> (BigDecimal) e.get("amount"))
                    .findFirst().orElse(BigDecimal.ZERO);

            BigDecimal creditAmount = ledgerEntries.stream()
                    .filter(e -> "CREDIT".equals(e.get("entry_type")))
                    .map(e -> (BigDecimal) e.get("amount"))
                    .findFirst().orElse(BigDecimal.ZERO);

            if (debitAmount.compareTo(paymentAmount) != 0 || creditAmount.compareTo(paymentAmount) != 0) {
                mismatches.add(new ReconciliationMismatch(paymentId, MismatchType.AMOUNT_MISMATCH,
                        String.format("Payment amount %s does not match DEBIT %s or CREDIT %s", paymentAmount,
                                debitAmount, creditAmount)));
            }
        }

        log.info("Reconciliation complete. Found {} mismatches.", mismatches.size());

        // Save the resulting report
        reportService.saveReport(mismatches);
    }
}
