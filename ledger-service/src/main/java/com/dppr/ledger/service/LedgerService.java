package com.dppr.ledger.service;

import com.dppr.common.enums.EntryType;
import com.dppr.common.exception.LedgerImbalanceException;
import com.dppr.common.service.AuditLogService;
import com.dppr.common.service.MetricsService;
import com.dppr.ledger.entity.LedgerEntry;
import com.dppr.ledger.repository.LedgerRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class LedgerService {

        private final LedgerRepository ledgerRepository;
        private final MetricsService metricsService;
        private final AuditLogService auditLogService;

        public LedgerService(LedgerRepository ledgerRepository, MetricsService metricsService,
                        AuditLogService auditLogService) {
                this.ledgerRepository = ledgerRepository;
                this.metricsService = metricsService;
                this.auditLogService = auditLogService;
        }

        /**
         * Records a double-entry bookkeeping transaction.
         * Ensures atomic commits and verifies total Debits == total Credits.
         */
        @Transactional
        public void createDoubleEntry(UUID transactionId, BigDecimal amount, UUID fromAccountId, UUID toAccountId) {
                log.info("Processing double entry. TxId: {}, Amount: {}, From: {}, To: {}", transactionId, amount,
                                fromAccountId, toAccountId);

                // Prevent duplicate processing
                if (ledgerRepository.existsByTransactionId(transactionId)) {
                        log.warn("Double entry for transaction {} already exists. Skipping duplicate processing.",
                                        transactionId);
                        return;
                }

                // 1. Create Debit Entry for sender
                LedgerEntry debitEntry = LedgerEntry.builder()
                                .transactionId(transactionId)
                                .accountId(fromAccountId)
                                .entryType(EntryType.DEBIT)
                                .amount(amount)
                                .build();
                ledgerRepository.save(debitEntry);

                // 2. Create Credit Entry for receiver
                LedgerEntry creditEntry = LedgerEntry.builder()
                                .transactionId(transactionId)
                                .accountId(toAccountId)
                                .entryType(EntryType.CREDIT)
                                .amount(amount)
                                .build();
                ledgerRepository.save(creditEntry);

                // 3. Verify exactly matching debits and credits for this single transaction
                BigDecimal totalDebits = ledgerRepository.sumByTransactionIdAndEntryType(transactionId,
                                EntryType.DEBIT);
                BigDecimal totalCredits = ledgerRepository.sumByTransactionIdAndEntryType(transactionId,
                                EntryType.CREDIT);

                if (totalDebits.compareTo(totalCredits) != 0) {
                        log.error("CRITICAL: Ledger Imbalance detected for TxId: {}. Debits: {}, Credits: {}",
                                        transactionId,
                                        totalDebits, totalCredits);
                        metricsService.incrementLedgerImbalance();

                        auditLogService.logEvent("LEDGER", transactionId, "IMBALANCE_DETECTED",
                                        "{\"debits\":" + totalDebits + ", \"credits\":" + totalCredits + "}");

                        throw new LedgerImbalanceException(
                                        "Ledger imbalance detected. Debits (" + totalDebits + ") do not match Credits ("
                                                        + totalCredits
                                                        + ")",
                                        transactionId.toString());
                }

                auditLogService.logEvent("LEDGER", transactionId, "DOUBLE_ENTRY_CREATED",
                                "{\"amount\":" + amount + "}");

                log.info("Successfully recorded balanced double entry for TxId: {}", transactionId);
        }

        public List<LedgerEntry> getEntriesByTransactionId(UUID transactionId) {
                return ledgerRepository.findByTransactionId(transactionId);
        }
}
