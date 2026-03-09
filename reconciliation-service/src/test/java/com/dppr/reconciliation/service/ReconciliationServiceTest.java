package com.dppr.reconciliation.service;

import com.dppr.common.dto.ReconciliationMismatch;
import com.dppr.common.enums.MismatchType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private ReconciliationReportService reportService;

    @InjectMocks
    private ReconciliationService reconciliationService;

    @Test
    void testMissingLedgerDetected() {
        UUID paymentId = UUID.randomUUID();
        Map<String, Object> paymentRow = new HashMap<>();
        paymentRow.put("id", paymentId);
        paymentRow.put("amount", new BigDecimal("100.00"));
        paymentRow.put("status", "SUCCESS");

        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(paymentRow));
        when(jdbcTemplate.queryForList(anyString(), eq(paymentId))).thenReturn(Collections.emptyList());

        reconciliationService.runReconciliation();

        ArgumentCaptor<List<ReconciliationMismatch>> captor = ArgumentCaptor.forClass(List.class);
        verify(reportService).saveReport(captor.capture());

        List<ReconciliationMismatch> mismatches = captor.getValue();
        assertEquals(1, mismatches.size());
        assertEquals(MismatchType.MISSING_LEDGER_ENTRY, mismatches.get(0).getMismatchType());
    }

    @Test
    void testAmountMismatchDetected() {
        UUID paymentId = UUID.randomUUID();
        Map<String, Object> paymentRow = new HashMap<>();
        paymentRow.put("id", paymentId);
        paymentRow.put("amount", new BigDecimal("100.00"));
        paymentRow.put("status", "SUCCESS");

        Map<String, Object> debitRow = new HashMap<>();
        debitRow.put("id", UUID.randomUUID());
        debitRow.put("entry_type", "DEBIT");
        debitRow.put("amount", new BigDecimal("90.00")); // Mismatch!

        Map<String, Object> creditRow = new HashMap<>();
        creditRow.put("id", UUID.randomUUID());
        creditRow.put("entry_type", "CREDIT");
        creditRow.put("amount", new BigDecimal("90.00"));

        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(paymentRow));
        when(jdbcTemplate.queryForList(anyString(), eq(paymentId))).thenReturn(List.of(debitRow, creditRow));

        reconciliationService.runReconciliation();

        ArgumentCaptor<List<ReconciliationMismatch>> captor = ArgumentCaptor.forClass(List.class);
        verify(reportService).saveReport(captor.capture());

        List<ReconciliationMismatch> mismatches = captor.getValue();
        assertEquals(1, mismatches.size());
        assertEquals(MismatchType.AMOUNT_MISMATCH, mismatches.get(0).getMismatchType());
    }

    @Test
    void testCleanReportGenerated() {
        UUID paymentId = UUID.randomUUID();
        Map<String, Object> paymentRow = new HashMap<>();
        paymentRow.put("id", paymentId);
        paymentRow.put("amount", new BigDecimal("100.00"));
        paymentRow.put("status", "SUCCESS");

        Map<String, Object> debitRow = new HashMap<>();
        debitRow.put("id", UUID.randomUUID());
        debitRow.put("entry_type", "DEBIT");
        debitRow.put("amount", new BigDecimal("100.00"));

        Map<String, Object> creditRow = new HashMap<>();
        creditRow.put("id", UUID.randomUUID());
        creditRow.put("entry_type", "CREDIT");
        creditRow.put("amount", new BigDecimal("100.00"));

        when(jdbcTemplate.queryForList(anyString())).thenReturn(List.of(paymentRow));
        when(jdbcTemplate.queryForList(anyString(), eq(paymentId))).thenReturn(List.of(debitRow, creditRow));

        reconciliationService.runReconciliation();

        ArgumentCaptor<List<ReconciliationMismatch>> captor = ArgumentCaptor.forClass(List.class);
        verify(reportService).saveReport(captor.capture());

        List<ReconciliationMismatch> mismatches = captor.getValue();
        assertEquals(0, mismatches.size()); // It is a clean report
    }
}
