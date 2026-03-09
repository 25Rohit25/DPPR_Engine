package com.dppr.ledger.service;

import com.dppr.common.enums.EntryType;
import com.dppr.common.exception.LedgerImbalanceException;
import com.dppr.common.service.AuditLogService;
import com.dppr.common.service.MetricsService;
import com.dppr.ledger.entity.LedgerEntry;
import com.dppr.ledger.repository.LedgerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {

    @Mock
    private LedgerRepository ledgerRepository;
    @Mock
    private MetricsService metricsService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private LedgerService ledgerService;

    @Test
    void testDoubleEntryCreated() {
        UUID txId = UUID.randomUUID();
        UUID fromAcc = UUID.randomUUID();
        UUID toAcc = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("150.00");

        when(ledgerRepository.existsByTransactionId(txId)).thenReturn(false);

        // We assume sum of entries matches correctly
        when(ledgerRepository.sumByTransactionIdAndEntryType(txId, EntryType.DEBIT)).thenReturn(amount);
        when(ledgerRepository.sumByTransactionIdAndEntryType(txId, EntryType.CREDIT)).thenReturn(amount);

        ledgerService.createDoubleEntry(txId, amount, fromAcc, toAcc);

        ArgumentCaptor<LedgerEntry> captor = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(ledgerRepository, times(2)).save(captor.capture());

        List<LedgerEntry> saved = captor.getAllValues();
        assertEquals(2, saved.size());

        boolean hasDebit = saved.stream()
                .anyMatch(e -> e.getEntryType() == EntryType.DEBIT && e.getAmount().compareTo(amount) == 0);
        boolean hasCredit = saved.stream()
                .anyMatch(e -> e.getEntryType() == EntryType.CREDIT && e.getAmount().compareTo(amount) == 0);

        assertTrue(hasDebit);
        assertTrue(hasCredit);
        verify(auditLogService).logEvent(eq("LEDGER"), eq(txId), eq("DOUBLE_ENTRY_CREATED"), anyString());
    }

    @Test
    void testDuplicateEntryPrevented() {
        UUID txId = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("50.00");

        when(ledgerRepository.existsByTransactionId(txId)).thenReturn(true);

        ledgerService.createDoubleEntry(txId, amount, UUID.randomUUID(), UUID.randomUUID());

        verify(ledgerRepository, never()).save(any());
        verify(metricsService, never()).incrementLedgerImbalance();
    }

    @Test
    void testImbalanceDetected() {
        UUID txId = UUID.randomUUID();
        BigDecimal amount = new BigDecimal("100.00");

        when(ledgerRepository.existsByTransactionId(txId)).thenReturn(false);

        // Simulate an imbalance
        when(ledgerRepository.sumByTransactionIdAndEntryType(txId, EntryType.DEBIT))
                .thenReturn(new BigDecimal("100.00"));
        when(ledgerRepository.sumByTransactionIdAndEntryType(txId, EntryType.CREDIT))
                .thenReturn(new BigDecimal("90.00"));

        assertThrows(LedgerImbalanceException.class,
                () -> ledgerService.createDoubleEntry(txId, amount, UUID.randomUUID(), UUID.randomUUID()));

        verify(metricsService).incrementLedgerImbalance();
        verify(auditLogService).logEvent(eq("LEDGER"), eq(txId), eq("IMBALANCE_DETECTED"), anyString());
    }
}
